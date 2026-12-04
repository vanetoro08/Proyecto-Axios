(ns axios.normalizador-test
  (:require [clojure.test :refer [deftest testing is]]
            [axios.normalizador :as n]))

(deftest test-tildes
  (testing "Quita tildes y convierte ñ"
    (is (= "cuando" (:texto (n/normalizar "Cuándo"))))
    (is (= "ano" (:texto (n/normalizar "año"))))
    (is (= "verguenza" (:texto (n/normalizar "vergüenza"))))))

(deftest test-numeros
  (testing "Convierte números en letras"
    (is (= "15 naves" (:texto (n/normalizar "quince naves"))))
    (is (= "2015" (:texto (n/normalizar "dos mil quince"))))
    (is (= "1000 naves" (:texto (n/normalizar "mil naves"))))
    (is (= "1500 naves" (:texto (n/normalizar "mil quinientos naves"))))
    (is (= "paz y agua" (:texto (n/normalizar "paz y agua"))))))

(deftest test-pregunta
  (testing "Detecta preguntas"
    (is (true? (:pregunta? (n/normalizar "¿Cuándo vendrán?"))))
    (is (true? (:pregunta? (n/normalizar "cuando vendran"))))
    (is (false? (:pregunta? (n/normalizar "queremos paz"))))))

(deftest test-contrato
  (testing "Devuelve el mapa del contrato"
    (let [r (n/normalizar "¿Cuándo vendrán?")]
      (is (= "¿Cuándo vendrán?" (:original r)))
      (is (= "¿cuando vendran?" (:texto r)))
      (is (true? (:pregunta? r))))))
;; --- Correcciones de la segunda revisión ---

(deftest test-limite-9999
  (testing "Más de 9.999 es un error de fase con tipo"
    (let [e (try (n/normalizar "diez mil naves") nil
                 (catch clojure.lang.ExceptionInfo e (ex-data e)))]
      (is (= :normalizador (:fase e)))
      (is (= :numero-fuera-de-rango (:tipo e)))))
  (testing "9.999 sí se acepta"
    (is (= "9999" (:texto (n/normalizar "nueve mil novecientos noventa y nueve"))))))

(deftest test-numero-pegado-a-signo
  (testing "El número se convierte aunque tenga un signo pegado"
    (is (= "esperamos 15." (:texto (n/normalizar "Esperamos quince."))))
    (is (= "¿cuantas naves? 15." (:texto (n/normalizar "¿Cuántas naves? Quince."))))
    (is (= "¡26 estrellas!" (:texto (n/normalizar "¡Veintiséis estrellas!"))))))

(deftest test-y-suelta
  (testing "Una y que no es parte de un número se conserva"
    (is (= "agua y 2 naves" (:texto (n/normalizar "agua y dos naves"))))
    (is (= "32 naves" (:texto (n/normalizar "treinta y dos naves"))))))

(deftest test-errores-con-tipo
  (testing "Entrada vacía y texto en Ozh traen :fase y :tipo"
    (is (= :entrada-vacia (:tipo (try (n/normalizar "  ") nil (catch clojure.lang.ExceptionInfo e (ex-data e))))))
    (is (= :texto-ozh (:tipo (try (n/normalizar "ʔasur") nil (catch clojure.lang.ExceptionInfo e (ex-data e))))))))

;; --- PP-47 (D-034): formas femeninas, "y una" y punto de miles ---

(deftest test-numeros-femeninos
  (testing "\"nave\" es femenino: doscientas, quinientas, veintiuna, veintiún"
    (is (= "llegaron 200 naves." (:texto (n/normalizar "Llegaron doscientas naves."))))
    (is (= "1500 naves" (:texto (n/normalizar "mil quinientas naves"))))
    (is (= "900 naves" (:texto (n/normalizar "novecientas naves"))))
    (is (= "21 naves" (:texto (n/normalizar "veintiuna naves"))))
    (is (= "21 naves" (:texto (n/normalizar "veintiún naves"))))))

(deftest test-un-una-despues-de-y
  (testing "\"un\" y \"una\" valen 1 solo después de la y de un número"
    (is (= "31 naves" (:texto (n/normalizar "treinta y una naves"))))
    (is (= "31 mensajes" (:texto (n/normalizar "treinta y un mensajes"))))
    (is (= "1001 naves" (:texto (n/normalizar "mil y una naves")))))
  (testing "en cualquier otro lugar siguen siendo artículos"
    (is (= "enviamos una nave." (:texto (n/normalizar "Enviamos una nave."))))
    (is (= "paz y una nave" (:texto (n/normalizar "paz y una nave"))))
    (is (= "un mensaje" (:texto (n/normalizar "un mensaje"))))))

(deftest test-punto-de-miles
  (testing "el punto separa los miles, como en el enunciado (9.999)"
    (is (= "llegaron 9999 naves." (:texto (n/normalizar "Llegaron 9.999 naves."))))
    (is (= "2015 naves" (:texto (n/normalizar "2.015 naves")))))
  (testing "un punto que no separa miles queda igual"
    (is (= "1.5 naves" (:texto (n/normalizar "1.5 naves"))))
    (is (= "15." (:texto (n/normalizar "15."))))))
