(ns axios.generador.numeros-test
  "PP-20: conversión posicional, límites y procedencia contra SQLite real."
  (:require [axios.bd :as bd]
            [axios.generador.numeros :as numeros]
            [clojure.test :refer [deftest is testing use-fixtures]]))

(defn- bd-temporal [f]
  (let [archivo (java.io.File/createTempFile "axios-numeros" ".db")]
    (.delete archivo)
    (try
      (binding [bd/*ruta-bd* (.getPath archivo)] (f))
      (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(defn- datos-error [f]
  (try (f) nil
       (catch clojure.lang.ExceptionInfo e (ex-data e))))

(deftest numeros-en-las-bases-del-manual
  (doseq [[n kethari ozh]
          [[0 "vo" "zu"]
           [1 "ti" "ois"]
           [5 "pai" "ulo"]
           [6 "ti-vo" "sab"]
           [10 "ti-mok" "ois-zu"]
           [15 "ra-sel" "ois-ulo"]
           [26 "mok-ra" "dav-sab"]
           [36 "ti-vo-vo" "kru-sab"]
           [2015 "ti-sel-ti-pai-pai" "dav-zu-ois-ulo"]
           [9999 "ti-ti-mok-ti-mok-sel" "hev-hev-hev-hev"]]]
    (testing (str "cantidad " n)
      (is (= kethari (numeros/en-kethari n)))
      (is (= ozh (numeros/en-ozh n))))))

(deftest conserva-las-fuentes-y-las-filas-de-cada-cifra
  (let [r (numeros/generar 2015 :ozh)
        conceptos [:dos :cero :uno :cinco]
        palabras (mapv #(assoc (bd/palabra-en % :ozh) :concepto %) conceptos)]
    (is (= :numero (:concepto r)))
    (is (= palabras (:componentes r)))
    (is (= (:fuente-id (first palabras)) (:fuente-id r)))
    (is (= (vec (distinct (map :fuente-id palabras))) (:fuentes-id r)))
    (is (every? #(and (pos? (:fuente-id %)) (pos? (:palabra-id %))) (:componentes r)))))

(deftest cero-tiene-una-cifra-y-no-se-pierden-ceros-interiores
  (is (= [:cero] (mapv :concepto (:componentes (numeros/generar 0 :kethari)))))
  (is (= [:uno :cero :cero :uno]
         (mapv :concepto (:componentes (numeros/generar 1001 :ozh))))))

(deftest rechaza-entradas-no-enteras-y-fuera-de-rango
  (doseq [n [nil "15" 1.5 15.0 1/2 true]]
    (is (= {:fase :generador :tipo :numero-invalido :detalle {:numero n}}
           (datos-error #(numeros/generar n :kethari)))))
  (doseq [n [-1 10000 999999999999999999999N]]
    (is (= :numero-fuera-de-rango
           (:tipo (datos-error #(numeros/generar n :ozh))))))
  (is (= :lengua-invalida
         (:tipo (datos-error #(numeros/generar 1 :otra))))))

(deftest se-adapta-a-la-base-el-separador-y-las-formas-vigentes
  (let [reglas-reales bd/reglas
        palabras-reales (into {} (map (fn [c] [c (bd/palabra-en c :kethari)]) [:cero :uno]))]
    (with-redefs [bd/reglas (fn [lengua]
                             (assoc (reglas-reales lengua)
                                    :numeros.base "2" :numeros.separador ":"))
                  bd/palabra-en (fn [concepto _lengua]
                                  (assoc (get palabras-reales concepto)
                                         :forma (if (= :cero concepto) "cifra-cero" "cifra-uno")
                                         :fuente-id (if (= :cero concepto) 20 30)))]
      (let [r (numeros/generar 6 :kethari)]
        (is (= "cifra-uno:cifra-uno:cifra-cero" (:forma r)))
        (is (= [:uno :uno :cero] (mapv :concepto (:componentes r))))
        (is (= [30 30 20] (mapv :fuente-id (:componentes r))))
        (is (= [30 20] (:fuentes-id r)))))))

(deftest reglas-incompletas-o-invalidas-no-inventan-valores
  (doseq [reglas [{:numeros.separador "-"}
                  {:numeros.base "6"}
                  {:numeros.base "6" :numeros.separador ""}]]
    (with-redefs [bd/reglas (constantly reglas)]
      (is (= :regla-ausente (:tipo (datos-error #(numeros/generar 15 :kethari)))))))
  (doseq [base ["1" "11" "no-es-base" "6.5"]]
    (with-redefs [bd/reglas (constantly {:numeros.base base :numeros.separador "-"})]
      (is (= :regla-invalida (:tipo (datos-error #(numeros/generar 15 :kethari))))))))

(deftest cifras-sin-respaldo-se-rechazan
  (let [palabra-dos (bd/palabra-en :dos :kethari)]
    (doseq [palabra [nil {:forma "sin-fuente"} {:forma "" :fuente-id 1}]]
      (with-redefs [bd/palabra-en (fn [concepto _lengua]
                                  (if (= :tres concepto) palabra palabra-dos))]
        (let [error (datos-error #(numeros/generar 15 :kethari))]
          (is (= :generador (:fase error)))
          (is (= :palabra-desconocida (:tipo error)))
          (is (= :tres (get-in error [:detalle :concepto]))))))))
