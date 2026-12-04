(ns axios.sin-traduccion-test
  "Palabras del español sin traducción (bitácora D-028): el corrector no las
  cambia por una palabra del léxico y la pregunta se rechaza con explicación.
  Cada prueba trabaja en una BD temporal, para no tocar axios.db."
  (:require [axios.bd :as bd]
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

(defn- rechazada-por [pregunta palabra]
  (let [r (pipeline/traducir pregunta)]
    (and (= :rechazada (:estado r))
         (empty? (:correcciones r))
         (= :palabra-desconocida (get-in r [:error :tipo]))
         (str/includes? (:explicacion r) (str "'" palabra "'")))))

(deftest las-palabras-sin-traduccion-estan-en-el-vocabulario
  (let [vocab (bd/vocabulario-es)]
    (is (contains? vocab "plantas"))
    (is (contains? vocab "tienen"))
    (is (contains? vocab "hoy"))))

(deftest no-se-transmite-una-palabra-cambiada-por-otra
  (testing "plantas no se vuelve planetas"
    (is (rechazada-por "¿Quieren plantas?" "plantas")))
  (testing "tienen no se vuelve vienen"
    (is (rechazada-por "¿Tienen naves?" "tienen")))
  (testing "guerra no se vuelve tierra: distancia 2 sin cambio de orden"
    (is (rechazada-por "¿Quieren guerra?" "guerra")))
  (testing "hombres no se vuelve hogares"
    (is (rechazada-por "¿Cuándo llegan los hombres?" "hombres"))))

(deftest los-errores-de-tecleo-se-siguen-corrigiendo
  (let [r (pipeline/traducir "¿Cuándo lleagn sus naves?")]
    (is (= :aprobada (:estado r)))
    (is (= [["lleagn" "llegan"]] (map (juxt :original :corregida) (:correcciones r))))))
