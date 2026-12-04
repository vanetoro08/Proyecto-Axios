(ns axios.generador.comun-test
  (:require [axios.bd :as bd]
            [axios.generador.comun :as comun]
            [axios.generador.kethari :as kethari]
            [axios.generador.numeros :as numeros]
            [clojure.test :refer [deftest is testing use-fixtures]])
  (:import (java.sql DriverManager)))

(defn- bd-temporal [f]
  (let [archivo (java.io.File/createTempFile "axios-comun" ".db")]
    (.delete archivo)
    (try
      (binding [bd/*ruta-bd* (.getPath archivo)] (f))
      (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(deftest la-variante-de-nosotros-conserva-su-identidad-real
  (let [p {:tipo :pronombre :persona 1 :numero :plural}
        presente (comun/pronombre p :kethari :presente (bd/reglas :kethari))
        pasado (comun/pronombre p :kethari :pasado (bd/reglas :kethari))]
    (is (= "anul" (:forma presente)))
    (is (= "anir" (:forma pasado)))
    (is (not= (:palabra-id presente) (:palabra-id pasado)))
    (is (= pasado (merge (bd/palabra-en :nosotros :kethari "anir")
                         (select-keys pasado [:concepto :reglas]))))
    (is (= 2 (get-in pasado [:reglas 0 :fuente-id])))))

(deftest las-palabras-funcionales-tienen-la-fuente-de-la-regla
  (let [p (comun/token-regla :ozh :particula.pregunta.defecto :particula)]
    (is (= "mar" (:forma p)))
    (is (= 4 (:fuente-id p)))
    (is (pos? (:regla-id p)))
    (is (nil? (:palabra-id p)))))

(deftest se-conservan-tokens-y-componentes-en-el-historial
  (let [arbol {:tipo :pregunta-si-no
               :sujeto {:tipo :pronombre :persona 1 :numero :plural}
               :verbo {:concepto :ver :tiempo :pasado :negado? true}
               :objeto {:tipo :sustantivo :concepto :nave :plural? true :cantidad 15}}
        traduccion (assoc (kethari/generar arbol) :valida? true :errores [])]
    (bd/registrar-pregunta! {:fecha "2026-11-27T12:00:00" :original "¿No vimos quince naves?"
                             :estado :aprobada :traducciones {:kethari traduccion}})
    (let [guardado (get-in (last (bd/historial)) [:traducciones :kethari :palabras])]
      (testing "no se pierden ka, las formas flexionadas ni ninguna cifra"
        (is (= (:palabras traduccion) guardado))
        (is (= "ka" (:forma (last guardado))))
        (is (= ["ra" "sel"] (mapv :forma (:componentes (second guardado)))))
        (is (= "nukorok" (:forma (nth guardado 3))))))))

(deftest falta-de-palabra-o-regla-es-un-error-de-generador
  (doseq [f [#(comun/palabra :sin-equivalente :kethari)
             #(comun/token-regla :ozh :regla-inexistente :particula)]]
    (let [e (try (f) nil (catch clojure.lang.ExceptionInfo e e))]
      (is (= :generador (:fase (ex-data e))))))
  (is (= "ra-sel" (:forma (numeros/generar 15 :kethari)))))

(deftest una-bd-anterior-conserva-su-historial-al-abrirse
  (let [p (comun/palabra :nave :kethari)]
    (bd/registrar-pregunta! {:fecha "2026-11-26T12:00:00" :original "anterior"
                             :estado :aprobada
                             :traducciones {:kethari {:texto (:forma p) :valida? true :palabras [p]}}})
    ;; Simula la BD previa a E3, que solo tiene la unión léxica.
    (with-open [c (DriverManager/getConnection (str "jdbc:sqlite:" bd/*ruta-bd*))
                s (.createStatement c)]
      (.executeUpdate s "DROP TABLE traduccion_traza"))
    (let [archivo (java.io.File. bd/*ruta-bd*)
          misma-bd (str (.getParent archivo) java.io.File/separator "."
                        java.io.File/separator (.getName archivo))]
      (binding [bd/*ruta-bd* misma-bd]
        (let [[h] (bd/historial)]
          (is (= "anterior" (:original h)))
          (is (= "kum" (get-in h [:traducciones :kethari :palabras 0 :forma]))))
        (bd/registrar-pregunta! {:fecha "2026-11-27T12:00:00" :original "nueva"
                                 :estado :aprobada
                                 :traducciones {:kethari {:texto (:forma p) :valida? true :palabras [p]}}})
        (is (= ["anterior" "nueva"] (mapv :original (bd/historial))))
        (is (= [p] (get-in (last (bd/historial)) [:traducciones :kethari :palabras])))))))
