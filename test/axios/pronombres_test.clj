(ns axios.pronombres-test
  "Persona y número de los pronombres en la BD (PP-47, bitácora D-034).
  Responsable: Vanessa."
  (:require [axios.bd :as bd]
            [axios.pipeline :as pipeline]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]))

(defn- bd-temporal [f]
  (let [archivo (java.io.File/createTempFile "axios-pron" ".db")]
    (.delete archivo)
    (try (binding [bd/*ruta-bd* (.getPath archivo)] (f))
         (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(deftest persona-y-numero-desde-la-bd
  (is (= {:persona 1 :numero :singular} (bd/pronombre-es :yo)))
  (is (= {:persona 2 :numero :singular} (bd/pronombre-es :usted)))
  (is (= {:persona 3 :numero :singular} (bd/pronombre-es :ella)))
  (is (= {:persona 2 :numero :plural} (bd/pronombre-es :ustedes)))
  (is (nil? (bd/pronombre-es :nave))))

(deftest nombre-del-sujeto-en-los-avisos
  (is (= "ustedes" (bd/pronombre-para-aviso 2 :plural)))
  (is (= "usted" (bd/pronombre-para-aviso 2 :singular)))
  (is (= "él" (bd/pronombre-para-aviso 3 :singular)))
  (is (= "ellos" (bd/pronombre-para-aviso 3 :plural))))

(deftest los-avisos-salen-igual-que-antes
  (is (some #{"Se interpretó 'llegan' como 'ustedes llegan' (D-010)."}
            (:avisos (pipeline/traducir "¿Cuándo llegan?"))))
  (is (some #{"Se interpretó 'su' como 'de ustedes' (D-010)."}
            (:avisos (pipeline/traducir "¿Dónde está su planeta?")))))

(deftest sin-la-tabla-el-pronombre-no-tiene-persona
  (testing "la persona sale de la BD y no del código"
    (with-open [c (java.sql.DriverManager/getConnection (str "jdbc:sqlite:" bd/*ruta-bd*))]
      (bd/pronombre-es :yo) ; crea la BD
      (.executeUpdate (.createStatement c) "DELETE FROM pronombre_es WHERE concepto_id = (SELECT id FROM concepto WHERE clave = 'yo')"))
    (is (nil? (bd/pronombre-es :yo)))))
