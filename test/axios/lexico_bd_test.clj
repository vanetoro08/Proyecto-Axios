(ns axios.lexico-bd-test
  "El léxico del español que usan el normalizador y la morfología sale de la BD,
  no del código (bitácora D-029). Si se cambia la BD, cambia lo que reconocen,
  sin tocar el código. Cada prueba trabaja en una BD temporal."
  (:require [axios.bd :as bd]
            [axios.morfologia :as morfologia]
            [axios.normalizador :as normalizador]
            [clojure.test :refer [deftest is testing use-fixtures]]))

(def ^:private en-transaccion @#'axios.bd/en-transaccion)
(def ^:private ejecutar-en! @#'axios.bd/ejecutar-en!)

(defn- ejecutar! [sql]
  (en-transaccion #(ejecutar-en! % sql)))

(defn- bd-temporal [f]
  (let [archivo (java.io.File/createTempFile "axios-prueba" ".db")]
    (.delete archivo)
    (try
      (binding [bd/*ruta-bd* (.getPath archivo)]
        (f))
      (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(deftest los-numeros-en-letras-salen-de-la-bd
  (testing "con la BD inicial, \"dos mil quince\" es 2015"
    (is (= "2015 ciclos" (:texto (normalizador/normalizar "dos mil quince ciclos")))))
  (testing "si se quita \"quince\" de la tabla numero_es, deja de convertirse"
    (ejecutar! "DELETE FROM numero_es WHERE forma = 'quince'")
    (is (= "quince naves" (:texto (normalizador/normalizar "quince naves"))))))

(deftest las-expresiones-de-dos-palabras-salen-de-la-bd
  (testing "\"territorios reclamados\" se junta en un sustantivo plural"
    (let [[t] (morfologia/analizar [{:tipo :palabra :lexema "territorios" :pos {:inicio 0 :fin 11}}
                                    {:tipo :palabra :lexema "reclamados" :pos {:inicio 12 :fin 22}}])]
      (is (= :territorio-reclamado (:concepto t)))
      (is (true? (:plural? t)))))
  (testing "una expresión nueva en la BD se reconoce sin cambiar el código"
    (ejecutar! "INSERT INTO concepto (clave, categoria) VALUES ('nave-nodriza', 'sustantivo')")
    (ejecutar! "INSERT INTO palabra (concepto_id, lengua, forma, fuente_id, vigente_desde)
                VALUES ((SELECT id FROM concepto WHERE clave = 'nave-nodriza'), 'es', 'nave nodriza', 7, '2026-11-29')")
    (let [[t] (morfologia/analizar [{:tipo :palabra :lexema "nave" :pos {:inicio 0 :fin 4}}
                                    {:tipo :palabra :lexema "nodriza" :pos {:inicio 5 :fin 12}}])]
      (is (= :nave-nodriza (:concepto t)))
      (is (false? (:plural? t))))))
