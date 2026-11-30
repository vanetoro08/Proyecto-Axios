(ns axios.antes-ninguno-test
  "\"antes\" marca el pasado (D-031) y \"ninguno\" se absorbe después de un verbo
  negado (D-032). Se prueba de punta a punta, contra las señales de los días 1,
  4 y 8. Cada prueba trabaja en una BD temporal con las dos semanas."
  (:require [axios.bd :as bd]
            [axios.pipeline :as pipeline]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]))

(defn- bd-temporal [f]
  (let [archivo (java.io.File/createTempFile "axios-prueba" ".db")]
    (.delete archivo)
    (try
      (binding [bd/*ruta-bd* (.getPath archivo)]
        (bd/cargar-archivo! "data/senales_semana2.txt" "2026-11-23")
        (f))
      (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(defn- traduccion [pregunta]
  (let [r (pipeline/traducir pregunta)]
    [(get-in r [:traducciones :kethari :texto]) (get-in r [:traducciones :ozh :texto])]))

(deftest antes-marca-el-pasado
  (testing "sale igual a la señal Ozh del día 1, y \"enviamos\" ya no queda en presente"
    (let [r (pipeline/traducir "Antes enviamos un mensaje.")]
      (is (= :aprobada (:estado r)))
      (is (= "ʔoka dra zi ʔenka vesh" (get-in r [:traducciones :ozh :texto])))
      (is (= "anir ombra salok" (get-in r [:traducciones :kethari :texto])))
      (is (= :pasado (get-in r [:arbol :verbo :tiempo])))
      (is (not-any? #(str/includes? % "D-015") (:avisos r)))))
  (testing "sale igual a la señal Ozh del día 8"
    (is (= ["iresh anir vael dunok" "ʔoka kesh zi oruvi thüm ʔenka"]
           (traduccion "Antes ellos visitaron nuestro mundo."))))
  (testing "sin \"antes\", \"enviamos\" sigue en presente con su aviso (D-015)"
    (let [r (pipeline/traducir "Enviamos mensajes.")]
      (is (= :presente (get-in r [:arbol :verbo :tiempo])))
      (is (some #(str/includes? % "D-015") (:avisos r))))))

(deftest antes-con-un-verbo-en-presente-se-rechaza
  (let [r (pipeline/traducir "Antes vienen ustedes.")]
    (is (= :rechazada (:estado r)))
    (is (str/includes? (:explicacion r) "'antes' indica pasado"))))

(deftest ninguno-despues-de-un-verbo-negado
  (testing "se absorbe en la negación, como en la señal del día 4"
    (is (= ["anir kum nukorok" "ʔoka ne ʔim zi ʔenka gor"]
           (traduccion "No vimos ninguna nave."))))
  (testing "antes del verbo niega sin \"no\": no se puede quitar y se rechaza"
    (let [r (pipeline/traducir "Ninguna nave llegó.")]
      (is (= :rechazada (:estado r)))
      (is (str/includes? (:explicacion r) "'ninguna' no tiene equivalente"))))
  (testing "sin negación tampoco se quita"
    (is (= :rechazada (:estado (pipeline/traducir "Vimos ninguna nave."))))))
