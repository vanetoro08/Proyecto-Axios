(ns axios.gui-test
  "Interfaz gráfica (PP-46, bitácora D-033). Responsable: Vanessa.
  Se prueban las acciones de cada botón y que las pestañas se armen; no hace
  falta pantalla. Cada prueba usa una BD temporal para no tocar axios.db."
  (:require [axios.bd :as bd]
            [axios.gui :as gui]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]))

(defn- bd-temporal [f]
  (let [archivo (java.io.File/createTempFile "axios-gui" ".db")]
    (.delete archivo)
    (try
      (binding [bd/*ruta-bd* (.getPath archivo)]
        (f))
      (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(deftest traducir-desde-la-ventana
  (testing "sin pregunta no se registra nada"
    (is (= "Escriba una pregunta." (:texto (gui/accion-traducir "   " false))))
    (is (empty? (bd/historial nil))))
  (testing "una pregunta aprobada muestra lo mismo que la consola y se registra una vez"
    (let [{:keys [resultado texto]} (gui/accion-traducir "¿Cuándo vendrán ustedes?" false)]
      (is (= :aprobada (:estado resultado)))
      (is (= "kom ulesh vinime ka" (get-in resultado [:traducciones :kethari :texto])))
      (is (str/includes? texto "Kethari:  kom ulesh vinime ka"))
      (is (not (str/includes? texto "Normalizador")))
      (is (= 1 (count (bd/historial nil))))))
  (testing "con la casilla de traza sale la salida de cada fase"
    (let [{:keys [texto]} (gui/accion-traducir "¿Cuándo vendrán ustedes?" true)]
      (is (str/includes? texto "1. Normalizador"))
      (is (str/includes? texto "5. Analizador sintáctico"))))
  (testing "una pregunta rechazada trae su explicación"
    (let [{:keys [resultado texto]} (gui/accion-traducir "¿Quién envió las plantas?" false)]
      (is (= :rechazada (:estado resultado)))
      (is (str/includes? texto "No se transmite:")))))

(deftest historial-palabra-y-cargar-desde-la-ventana
  (gui/accion-traducir "¿Cuándo vendrán ustedes?" false)
  (testing "historial, con y sin fecha"
    (is (str/includes? (gui/accion-historial "") "¿Cuándo vendrán ustedes?"))
    (is (str/includes? (gui/accion-historial "2999-01-01") "No hay preguntas desde 2999-01-01.")))
  (testing "palabra, con y sin fecha"
    (is (= "Escriba una palabra en español, Kethari u Ozh." (gui/accion-palabra "" "")))
    (is (str/includes? (gui/accion-palabra "teka" "") "teka (Kethari) = \"tierra\""))
    (is (str/includes? (gui/accion-palabra " teka " "2026-11-10") "teka (Kethari)")))
  (testing "cargar la semana 2"
    (let [texto (gui/accion-cargar "data/senales_semana2.txt")]
      (is (str/includes? texto "Señales nuevas:       6"))
      (is (str/includes? texto "Correcciones nuevas:  1")))))

(deftest las-cuatro-pestanas
  (let [pestanas (gui/crear-pestanas nil)]
    (is (= ["Traducir" "Historial" "Palabra" "Cargar señales"]
           (mapv #(.getTitleAt pestanas %) (range (.getTabCount pestanas)))))))
