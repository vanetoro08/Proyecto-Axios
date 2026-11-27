(ns axios.generador.ozh-test
  "Pruebas del generador Ozh con SQLite y señales reales, sin dobles de BD."
  (:require [axios.bd :as bd]
            [axios.generador.ozh :as ozh]
            [clojure.test :refer [deftest is testing use-fixtures]])
  (:import (java.sql DriverManager)))

(defn- bd-temporal [f]
  (let [archivo (java.io.File/createTempFile "axios-ozh" ".db")]
    (.delete archivo)
    (try
      (binding [bd/*ruta-bd* (.getPath archivo)] (f))
      (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(defn- semana-2! []
  (bd/cargar-archivo! "data/senales_semana2.txt" "2026-11-23"))

(defn- pronombre [persona numero]
  {:tipo :pronombre :persona persona :numero numero :inferido? false})

(defn- nombre [concepto]
  {:tipo :sustantivo :concepto concepto :plural? false :cantidad nil :poseedor nil})

(defn- arbol [verbo tiempo sujeto objeto]
  {:tipo :afirmacion :interrogativo nil :sujeto sujeto
   :verbo {:concepto verbo :tiempo tiempo :negado? false} :objeto objeto})

(defn- pregunta [a concepto rol]
  (assoc a :tipo (if concepto :pregunta-abierta :pregunta-si-no)
           :interrogativo (when concepto {:concepto concepto :rol rol})))

(defn- texto [a] (:texto (ozh/generar a)))

(defn- cargar-senales! [contenido]
  (let [archivo (java.io.File/createTempFile "axios-ozh-senal" ".txt")]
    (try
      (spit archivo contenido :encoding "UTF-8")
      (bd/cargar-archivo! (.getPath archivo) "2026-11-24")
      (finally (.delete archivo)))))

(defn- cambiar-regla! [clave valor]
  ;; Fuerza la inicialización antes de abrir una conexión JDBC propia.
  (bd/reglas :ozh)
  (with-open [c (DriverManager/getConnection (str "jdbc:sqlite:" bd/*ruta-bd*))
              ps (.prepareStatement c "UPDATE regla SET valor = ? WHERE lengua = 'ozh' AND clave = ? AND vigente_hasta IS NULL")]
    (.setString ps 1 valor)
    (.setString ps 2 (name clave))
    (.executeUpdate ps)))

(deftest reglas-del-manual-y-arboles-del-contrato
  (semana-2!)
  (let [yo (pronombre 1 :singular)
        nosotros (pronombre 1 :plural)
        ustedes (pronombre 2 :plural)
        ellos (pronombre 3 :plural)]
    (doseq [[descripcion a esperado]
            [["pregunta futura con partícula de la señal 5"
              (pregunta (arbol :venir :futuro ustedes nil) :cuando :tiempo)
              "venu ʔasur mar shavi wem"]
             ["afirmación de participantes"
              (arbol :querer :presente nosotros (nombre :paz))
              "lom mar ʔenka ilu"]
             ["afirmación de terceros"
              (arbol :querer :presente ellos (nombre :paz))
              "lom tho oruvi ilu"]
             ["palabra con símbolo glotal final"
              (arbol :querer :presente yo (nombre :agua))
              "lom mar ʔen naʔ"]
             ["sin flexión plural del sustantivo"
              (arbol :enviar :presente nosotros (assoc (nombre :mensaje) :plural? true))
              "dra mar ʔenka vesh"]
             ["cantidad y poseedor nominal"
              (pregunta (arbol :venir :presente
                               (assoc (nombre :nave) :plural? true :cantidad 15 :poseedor ustedes) nil)
                        :cuando :tiempo)
              "ʔasur mar ois-ulo gor shavi wem"]
             ["negación y pasado explícito D-012"
              (assoc-in (arbol :ver :pasado nosotros (nombre :nave)) [:verbo :negado?] true)
              "ʔoka ne ʔim zi ʔenka gor"]
             ["negación de pregunta"
              (assoc-in (pregunta (arbol :venir :presente ustedes nil) nil nil)
                        [:verbo :negado?] true)
              "ne ʔasur mar shavi"]
             ["el prefijo se suma a raíz glotal"
              (pregunta (arbol :ver :presente ustedes (nombre :nave)) nil nil)
              "ʔaʔim mar shavi gor"]
             ["quien ocupa el sujeto y aparece al final"
              (pregunta (arbol :enviar :pasado nil (nombre :mensaje)) :quien :sujeto)
              "ʔoka ʔadra tho vesh wis"]
             ["quien como objeto"
              (pregunta (arbol :escuchar :presente ustedes nil) :quien :objeto)
              "ʔanem tho shavi wis"]
             ["cantidad preguntada con sujeto nominal"
              (assoc-in (pregunta (arbol :venir :pasado (assoc (nombre :nave) :plural? true) nil)
                                 :cuantos :cantidad)
                        [:interrogativo :sobre] :sujeto)
              "ʔoka ʔasur mar gor wak"]
             ["futuro perifrástico ya resuelto por el parser"
              (arbol :esperar :futuro nosotros (assoc (nombre :ciclo) :cantidad 2015 :plural? true))
              "venu bo mar ʔenka dav-zu-ois-ulo drüm"]
             ["límite máximo de cantidad"
              (arbol :ver :pasado nosotros (assoc (nombre :estrella) :cantidad 9999 :plural? true))
              "ʔoka ʔim zi ʔenka hev-hev-hev-hev ral"]
             ["cero conserva su cifra"
              (arbol :querer :presente yo (assoc (nombre :nave) :cantidad 0))
              "lom mar ʔen zu gor"]
             ["tierra conserva equivalente Ozh tras corregir Kethari"
              (arbol :querer :presente yo (nombre :tierra))
              "lom mar ʔen mak"]]]
      (testing descripcion (is (= esperado (texto a)))))))

(deftest prioridad-de-particulas-en-preguntas
  (let [ustedes (pronombre 2 :plural)
        cuando-escuchan (pregunta (arbol :escuchar :presente ustedes nil) :cuando :tiempo)
        cuando-vienen (pregunta (arbol :venir :presente ustedes nil) :cuando :tiempo)]
    (testing "sin semana 2 se copia el interrogativo cuando de la señal 5"
      (is (= "ʔanem mar shavi wem" (texto cuando-escuchan))))
    (semana-2!)
    (testing "mismo verbo supera mismo interrogativo: la señal 9 aporta tho"
      (is (= "ʔanem tho shavi wem" (texto cuando-escuchan))))
    (cargar-senales! "SENAL|11|ozh|ʔasur tho shavi wor|¿Dónde vienen ustedes? [tho]\n")
    (testing "verbo e interrogativo juntos superan una señal más reciente del mismo verbo"
      (is (= "ʔasur mar shavi wem" (texto cuando-vienen))))
    (testing "sin mismo verbo se copia el mismo interrogativo"
      (is (= "ʔaha tho shavi wor"
             (texto (pregunta (arbol :ser :presente ustedes nil) :donde :lugar)))))))

(deftest desempate-prefiere-la-senal-mas-reciente-del-mismo-patron
  (semana-2!)
  (let [a (pregunta (arbol :venir :presente (pronombre 2 :plural) nil) :cuando :tiempo)]
    (is (= "ʔasur mar shavi wem" (texto a)))
    (cargar-senales! "SENAL|12|ozh|ʔasur tho shavi wem|¿Cuándo vienen ustedes? [tho]\n")
    (let [resultado (ozh/generar a)
          particula (second (:palabras resultado))
          senal (first (filter #(= 12 (:dia %)) (bd/senales :ozh)))]
      (is (= "ʔasur tho shavi wem" (:texto resultado)))
      (is (= (:id senal) (:senal-id particula)))
      (is (= (:fuente-id senal) (:fuente-id particula))))))

(deftest particula-por-defecto-se-lee-de-la-regla-vigente
  (let [a (pregunta (arbol :ser :presente (pronombre 2 :plural) (nombre :criatura)) nil nil)]
    (is (= "ʔaha mar shavi fen" (texto a)))
    (cambiar-regla! :particula.pregunta.defecto "tho")
    (is (= "ʔaha tho shavi fen" (texto a)))
    (is (= :particula.pregunta.defecto
           (:regla (second (:palabras (ozh/generar a))))))))

(deftest afirmaciones-comparan-tiempo-verbo-y-sujeto
  (let [nosotros (pronombre 1 :plural)
        ustedes (pronombre 2 :plural)
        ellos (pronombre 3 :plural)]
    (testing "P03 presente no copia la señal pasada de enviar nosotros"
      (is (= "dra mar ʔenka vesh"
             (texto (arbol :enviar :presente nosotros (nombre :mensaje)))))
      (is (= "ʔoka dra zi ʔenka vesh"
             (texto (arbol :enviar :pasado nosotros (nombre :mensaje))))))
    (testing "P04 pasado no copia la señal futura de quince naves"
      (is (= "ʔoka sur zi ois-ulo gor"
             (texto (arbol :venir :pasado (assoc (nombre :nave) :cantidad 15) nil)))))
    (testing "la señal pasada sin marcador D-012 tampoco se copia al presente"
      (is (= "ʔim mar ʔenka gor"
             (texto (arbol :ver :presente nosotros (nombre :nave))))))
    (testing "la coincidencia de verbo no basta si el sujeto difiere"
      (cargar-senales! "SENAL|11|ozh|lom tho sha ilu|Tú quieres paz. [tho]\n")
      (is (= "lom mar shavi ilu" (texto (arbol :querer :presente ustedes (nombre :paz))))))
    (testing "misma afirmación copia evidencia aunque difiera del fallback"
      (cargar-senales! "SENAL|12|ozh|lom mar oruvi ilu|Ellos quieren paz. [mar]\n")
      (is (= "lom mar oruvi ilu" (texto (arbol :querer :presente ellos (nombre :paz))))))))

(deftest sujeto-nominal-incluye-poseedor-en-la-comparacion
  (cargar-senales! "SENAL|11|ozh|sur mar gor shavi|Viene la nave de ustedes. [mar]\n")
  (testing "nave y nave de ustedes son sujetos distintos"
    (is (= "sur tho gor" (texto (arbol :venir :presente (nombre :nave) nil))))
    (is (= "sur mar gor shavi"
           (texto (arbol :venir :presente
                         (assoc (nombre :nave) :poseedor (pronombre 2 :plural)) nil))))))

(deftest pronombre-como-objeto-no-se-confunde-siempre-con-poseedor
  (cargar-senales! "SENAL|11|ozh|ʔim mar gor shavi|La nave los ve a ustedes. [mar]\n")
  (let [ustedes (pronombre 2 :plural)
        como-objeto (arbol :ver :presente (nombre :nave) ustedes)
        como-poseedor (arbol :ver :presente (assoc (nombre :nave) :poseedor ustedes) nil)]
    (testing "una partición completa tiene nave como sujeto y ustedes como objeto"
      (let [resultado (ozh/generar como-objeto)]
        (is (= "ʔim mar gor shavi" (:texto resultado)))
        (is (:senal-id (second (:palabras resultado))))))
    (testing "la lectura con poseedor también es sintácticamente posible"
      (let [resultado (ozh/generar como-poseedor)]
        (is (= "ʔim mar gor shavi" (:texto resultado)))
        (is (:senal-id (second (:palabras resultado))))))
    (testing "sin partición compatible no se presupone que el pronombre sea poseedor"
      (is (= "ʔim tho gor" (texto (arbol :ver :presente (nombre :nave) nil)))))))

(deftest sujeto-univoco-permite-un-objeto-distinto
  (cargar-senales! "SENAL|11|ozh|ʔim mar gor shavi|La nave los ve a ustedes. [mar]\n")
  (cargar-senales! "SENAL|12|ozh|ʔim mar gor vesh|La nave ve el mensaje. [mar]\n")
  (testing "la segunda señal tiene un único sujeto: nave"
    (is (= "ʔim mar gor ral"
           (texto (arbol :ver :presente (nombre :nave) (nombre :estrella)))))))

(deftest reglas-y-fuentes-de-las-palabras-compuestas
  (semana-2!)
  (let [a (pregunta (arbol :venir :futuro (pronombre 2 :plural) nil) :cuando :tiempo)
        {:keys [lengua texto palabras]} (ozh/generar a)
        verbo (second palabras)]
    (is (= :ozh lengua))
    (is (= "venu ʔasur mar shavi wem" texto))
    (is (every? :fuente-id palabras))
    (is (every? #(or (:palabra-id %) (:regla-id %) (:senal-id %)) palabras))
    (is (= :prefijo.pregunta (:regla (first (:componentes verbo)))))
    (is (= :venir (:concepto (second (:componentes verbo)))))
    (is (every? :fuente-id (:componentes verbo)))))

(deftest no-inventa-equivalentes
  (semana-2!)
  (try
    (ozh/generar (arbol :querer :presente (pronombre 1 :singular) (nombre :territorio-reclamado)))
    (is false "No hay equivalente Ozh de territorio reclamado en la BD.")
    (catch clojure.lang.ExceptionInfo e
      (is (= :generador (:fase (ex-data e))))
      (is (= :palabra-desconocida (:tipo (ex-data e)))))))

(deftest senales-malformadas-no-sustituyen-evidencia-conocida
  (let [a (pregunta (arbol :venir :presente (pronombre 2 :plural) nil) :cuando :tiempo)]
    (cargar-senales! "SENAL|99|ozh|ʔasur desconocida shavi wem|Dato sin partícula válida.\n")
    (is (= "ʔasur mar shavi wem" (texto a)))))

(deftest arbol-incompleto-se-rechaza-con-error-de-fase
  (doseq [a [(arbol :venir :presente nil nil)
             (assoc (arbol :venir :presente (pronombre 1 :singular) nil) :tipo :otro)
             (assoc (arbol :venir :presente (pronombre 1 :singular) nil) :tipo :pregunta-abierta)
             (arbol nil :presente (pronombre 1 :singular) nil)
             (arbol :venir :presente {:concepto :nave} nil)
             (assoc-in (arbol :venir :presente (pronombre 1 :singular) nil)
                       [:verbo :tiempo] :otro)]]
    (try
      (ozh/generar a)
      (is false "El árbol no cumple el contrato.")
      (catch clojure.lang.ExceptionInfo e
        (is (= :generador (:fase (ex-data e))))
        (is (= :estructura-invalida (:tipo (ex-data e))))))))

