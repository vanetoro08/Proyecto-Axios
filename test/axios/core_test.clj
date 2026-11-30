(ns axios.core-test
  "Pruebas del modo traza (PP-35) y de lo que el pipeline guarda cuando una fase
  falla. Responsable: Vanessa. Cada prueba trabaja en una BD temporal."
  (:require [axios.bd :as bd]
            [axios.core :as core]
            [axios.parser :as parser]
            [axios.pipeline :as pipeline]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]))

(defn- bd-temporal [f]
  (let [archivo (java.io.File/createTempFile "axios-prueba" ".db")]
    (.delete archivo)
    (try
      (binding [bd/*ruta-bd* (.getPath archivo)]
        (f))
      (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(defn- traza [pregunta]
  (with-out-str (core/ejecutar ["traducir" pregunta "--traza"])))

(def ^:private titulos
  ["1. Normalizador" "2. Analizador léxico" "3. Corrector" "4. Morfología"
   "5. Analizador sintáctico" "6. Generadores y validadores"])

(defn- fases-mostradas [salida]
  (filterv #(str/includes? salida %) titulos))

;; ---------------------------------------------------------------------------
;; Modo traza
;; ---------------------------------------------------------------------------

(deftest la-traza-muestra-las-seis-fases
  (let [salida (traza "¿Cuándo lleagn sus quince naves?")]
    (is (= titulos (fases-mostradas salida)))
    (testing "cada fase muestra su salida"
      (is (str/includes? salida "¿cuando lleagn sus 15 naves?"))   ; normalizador
      (is (str/includes? salida "posición 8–14"))                  ; lexer, con posición
      (is (str/includes? salida "lleagn → llegan (distancia 2)"))  ; corrector
      (is (str/includes? salida "verbo llegar, presente"))         ; morfología
      (is (str/includes? salida "nave, plural, cantidad 15"))      ; árbol
      (is (str/includes? salida "Validador: la reconoce como válida")))
    (testing "después de la traza va el resultado de siempre"
      (is (str/includes? salida "Registrada con id")))))

(deftest la-traza-se-detiene-en-la-fase-que-fallo
  (testing "palabra sin equivalente: llega hasta el parser"
    (let [salida (traza "¿Están en su planeta?")]
      (is (= (subvec titulos 0 5) (fases-mostradas salida)))
      (is (str/includes? salida "se detuvo aquí (palabra-desconocida)"))
      (is (str/includes? salida "No se transmite:"))))
  (testing "carácter inválido: llega hasta el lexer"
    (let [salida (traza "¿Cuándo vienen # ustedes?")]
      (is (= (subvec titulos 0 2) (fases-mostradas salida)))
      (is (str/includes? salida "se detuvo aquí (caracter-invalido)")))))

(deftest sin-traza-solo-sale-el-resultado
  (let [salida (with-out-str (core/ejecutar ["traducir" "¿Cuándo vendrán ustedes?"]))]
    (is (empty? (fases-mostradas salida)))
    (is (str/includes? salida "Kethari:"))))

;; ---------------------------------------------------------------------------
;; Lo que guarda el pipeline cuando una fase falla
;; ---------------------------------------------------------------------------

(deftest una-pregunta-rechazada-conserva-lo-que-hicieron-las-fases-anteriores
  (let [r (pipeline/traducir "¿Están en su planeeta?")]
    (is (= :rechazada (:estado r)))
    (is (= :parser (get-in r [:error :fase])))
    (testing "quedan la normalización, los tokens y las correcciones"
      (is (= "¿estan en su planeeta?" (get-in r [:normalizado :texto])))
      (is (seq (:tokens r)))
      (is (= [["planeeta" "planeta"]] (map (juxt :original :corregida) (:correcciones r)))))
    (testing "y la corrección también queda en el historial"
      (is (= [{:original "planeeta" :corregida "planeta" :distancia 1}]
             (:correcciones (last (bd/historial))))))))

(deftest un-error-inesperado-tambien-se-registra
  (testing "si el código falla con una excepción que no es de fase, la pregunta no se pierde (condición 1)"
    (with-redefs [parser/analizar (fn [_] (throw (NullPointerException. "falla simulada")))]
      (let [r (pipeline/traducir "¿Cuándo vendrán ustedes?")]
        (is (= :rechazada (:estado r)))
        (is (= :pipeline (get-in r [:error :fase])))
        (is (= :error-interno (get-in r [:error :tipo])))
        (is (pos? (:id r)))
        (is (= :rechazada (:estado (last (bd/historial)))))))))

;; ---------------------------------------------------------------------------
;; Correcciones, traducciones no enviadas y pregunta escrita en la consola (PP-44)
;; ---------------------------------------------------------------------------

(defn- salida-de [& args]
  (with-out-str (core/ejecutar (vec args))))

(deftest traducir-muestra-las-correcciones
  (let [salida (salida-de "traducir" "¿Cuándo lleagn sus naves?")]
    (is (str/includes? salida "Corrección: 'lleagn' → 'llegan' (distancia 2)"))
    (is (str/includes? salida "Kethari:"))))

(deftest una-rechazada-muestra-lo-que-no-se-envio
  (bd/cargar-archivo! "data/senales_semana2.txt" "2026-11-23")
  (let [salida (salida-de "traducir" "¿Quieren nuestra tierra?")]
    (testing "Kethari no se pudo generar y Ozh sí, pero no se envió (D-009)"
      (is (str/includes? salida "No se transmite:"))
      (is (str/includes? salida "Kethari: no se pudo generar (el motivo está en la explicación)."))
      (is (str/includes? salida "Ozh (no se envió):"))))
  (testing "el historial muestra lo mismo"
    (let [salida (salida-de "historial")]
      (is (str/includes? salida "Kethari: no se pudo generar (el motivo está en la explicación)."))
      (is (str/includes? salida "Ozh (no se envió):")))))

(deftest el-historial-muestra-las-correcciones
  (salida-de "traducir" "¿Cuándo lleagn sus naves?")
  (is (str/includes? (salida-de "historial") "Corrección: 'lleagn' → 'llegan' (distancia 2)")))

(deftest la-traza-muestra-el-generador-que-fallo
  (bd/cargar-archivo! "data/senales_semana2.txt" "2026-11-23")
  (let [salida (traza "¿Quieren nuestra tierra?")]
    (is (str/includes? salida "6. Generadores y validadores"))
    (is (str/includes? salida "Kethari: no se pudo generar:"))
    (is (str/includes? salida "Ozh: "))))

(deftest sin-pregunta-la-pide-en-la-consola
  (testing "con tildes, ñ y signos llega completa"
    (let [salida (with-in-str "¿Cuándo vendrán ustedes?\n" (salida-de "traducir"))]
      (is (str/includes? salida "Escriba la pregunta:"))
      (is (str/includes? salida "Pregunta: ¿Cuándo vendrán ustedes?"))
      (is (str/includes? salida "kom ulesh vinime ka"))))
  (testing "también con --traza"
    (let [salida (with-in-str "¿Cuándo vendrán ustedes?\n" (salida-de "traducir" "--traza"))]
      (is (str/includes? salida "1. Normalizador"))
      (is (str/includes? salida "kom ulesh vinime ka")))))

(deftest avisa-si-la-consola-dano-la-pregunta
  (testing "con '?' entre letras, como llega desde una consola mal configurada"
    (is (str/includes? (salida-de "traducir" "?Cu?ndo vendr?n ustedes?")
                       "Ojo: la consola dañó las tildes")))
  (testing "con el carácter de reemplazo"
    (is (str/includes? (salida-de "traducir" "\uFFFDCu\uFFFDndo vienen?")
                       "Ojo: la consola dañó las tildes")))
  (testing "una pregunta normal no avisa"
    (is (not (str/includes? (salida-de "traducir" "¿Cuándo vendrán ustedes?")
                            "Ojo:")))))
