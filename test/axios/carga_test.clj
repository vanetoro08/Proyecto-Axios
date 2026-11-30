(ns axios.carga-test
  "Revisión de las palabras de las señales al cargar (PP-31, bitácora D-030).
  Responsable: Vanessa. Cada prueba trabaja en una BD temporal y con archivos
  temporales, para no tocar axios.db ni data/."
  (:require [axios.bd :as bd]
            [axios.carga :as carga]
            [axios.core :as core]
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

(defn- archivo-con [& lineas]
  (let [f (java.io.File/createTempFile "senales-prueba" ".txt")]
    (.deleteOnExit f)
    (spit f (str/join "\n" lineas) :encoding "UTF-8")
    (.getPath f)))

(def ^:private archivo-nuevo
  ["# senales_prueba.txt · Axios · manual versión 0.9"
   "SENAL|11|kethari|anir vresh salok|Nosotros enviamos algo."
   "SENAL|11|ozh|lom tho oruvi blim|Ellos quieren algo. [tho]"
   "SENAL|12|desconocida||Otra voz que nadie entiende."])

(deftest las-senales-de-axios-no-traen-palabras-desconocidas
  (testing "la semana 2 se lee completa con los validadores"
    (let [r (carga/cargar "data/senales_semana2.txt" "2026-11-23")]
      (is (= 6 (:senales r)))
      (is (empty? (:desconocidas r)))
      (is (empty? (:avisos r))))))

(deftest una-palabra-nueva-se-reporta-y-queda-sin-traduccion
  (let [r (carga/cargar (apply archivo-con archivo-nuevo) "2026-12-01")]
    (testing "las señales entran igual"
      (is (= 3 (:senales r))))
    (testing "se reporta cada palabra que no está en el manual, con su línea"
      (is (= [{:linea 2 :dia 11 :voz "kethari" :forma "vresh"}
              {:linea 3 :dia 11 :voz "ozh" :forma "blim"}]
             (:desconocidas r))))
    (testing "palabra la muestra como sin traducción, con la señal de donde salió"
      (is (= [{:lengua :kethari :dia 11 :desde "2026-12-01"}]
             (map #(select-keys % [:lengua :dia :desde])
                  (:sin-traduccion (bd/palabra-info "vresh" nil)))))
      (is (empty? (:significados (bd/palabra-info "vresh" nil)))))
    (testing "no se le inventa un significado: no entra a la tabla palabra"
      (is (nil? (bd/palabra-en :vresh :kethari)))
      (is (not (contains? (bd/formas :kethari) "vresh"))))))

(deftest cargar-otra-vez-no-repite-el-aviso
  (let [ruta (apply archivo-con archivo-nuevo)]
    (carga/cargar ruta "2026-12-01")
    (let [r (carga/cargar ruta "2026-12-02")]
      (is (= 3 (:repetidas r)))
      (is (empty? (:desconocidas r)))
      (is (= 1 (count (:sin-traduccion (bd/palabra-info "vresh" nil))))))))

(deftest la-cli-muestra-las-palabras-desconocidas
  (let [ruta   (apply archivo-con archivo-nuevo)
        salida (with-out-str (core/ejecutar ["cargar" ruta]))]
    (is (str/includes? salida "Palabras que no están en el manual"))
    (is (str/includes? salida "Línea 2 (día 11, kethari): 'vresh'"))
    (is (str/includes? salida "Línea 3 (día 11, ozh): 'blim'")))
  (let [salida (with-out-str (core/ejecutar ["palabra" "vresh"]))]
    (is (str/includes? salida "vresh (Kethari): aparece en la señal del día 11"))
    (is (not (str/includes? salida "no está en la base de datos")))))
