(ns axios.generador.kethari-test
  "Pruebas de PP-22 contra el parser y la BD SQLite real."
  (:require [axios.bd :as bd]
            [axios.corrector :as corrector]
            [axios.generador.kethari :as kethari]
            [axios.lexer :as lexer]
            [axios.morfologia :as morfologia]
            [axios.normalizador :as normalizador]
            [axios.parser :as parser]
            [axios.validador.kethari :as validador]
            [clojure.test :refer [deftest is testing use-fixtures]])
  (:import (java.io File)
           (java.sql DriverManager)))

(defn- bd-temporal [f]
  (let [archivo (File/createTempFile "axios-generador-kethari-" ".db")]
    (try
      (binding [bd/*ruta-bd* (.getPath archivo)]
        (bd/reglas :kethari)
        (f))
      (finally (.delete archivo)))))

(use-fixtures :each bd-temporal)

(defn- sql! [sentencia]
  (with-open [c (DriverManager/getConnection (str "jdbc:sqlite:" bd/*ruta-bd*))
              s (.createStatement c)]
    (.executeUpdate s sentencia)))

(defn- arbol [texto]
  (-> texto normalizador/normalizar :texto lexer/tokenizar
      (corrector/corregir (bd/vocabulario-es)) :tokens morfologia/analizar parser/analizar))

(defn- traducir [texto] (kethari/generar (arbol texto)))

(defn- error-de [f]
  (try (f) nil (catch clojure.lang.ExceptionInfo e (ex-data e))))

(deftest traduce-el-arbol-completo-con-las-decisiones-del-equipo
  (doseq [[es esperado]
          [["Yo quiero agua" "an dahl thal"]
           ["Queremos paz" "anul parn thal"]
           ["No los vimos a ustedes" "anir ulesh nukorok"]
           ["Ellos visitaron nuestro mundo" "iresh anir vael dunok"]
           ["Esperaremos seis ciclos" "anul ti-vo lunesh tepime"]
           ["¿Cuándo vendrán ustedes?" "kom ulesh vinime ka"]
           ["¿Cuándo llegan sus quince naves?" "kom ulesh ra-sel kumesh vin ka"]
           ["¿Quién envió el mensaje?" "sem ombra salok ka"]
           ["¿A quién escuchan ustedes?" "sem ulesh rhu ka"]
           ["¿Qué quieren ellos?" "kel iresh thal ka"]
           ["¿Es él una criatura?" "ir yorr mi ka"]
           ["¿Cuántas naves llegaron?" "kai kumesh vinok ka"]
           ["¿Cuántas naves quieren ustedes?" "kai kumesh ulesh thal ka"]]]
    (testing es
      (let [salida (traducir es)]
        (is (= :kethari (:lengua salida)))
        (is (= esperado (:texto salida)))
        (is (:valida? (validador/validar (:texto salida))))))))

(deftest cantidad-prevalece-sobre-plural-del-espanol
  (let [base (arbol "Vimos naves")]
    (doseq [[n plural? esperado] [[1 true "anir ti kum korok"]
                                [0 false "anir vo kumesh korok"]
                                [15 false "anir ra-sel kumesh korok"]]]
      (is (= esperado (:texto (kethari/generar
                              (-> base
                                  (assoc-in [:objeto :cantidad] n)
                                  (assoc-in [:objeto :plural?] plural?))))))))
  (testing "kai exige plural aunque el árbol traiga singular"
    (is (= "kai kumesh vinok ka"
           (:texto (kethari/generar (assoc-in (arbol "¿Cuántas naves llegaron?")
                                              [:sujeto :plural?] false)))))))

(deftest conserva-versiones-lexicas-y-fuentes-de-reglas
  (let [salida (traducir "¿No vieron ustedes quince naves?")
        palabras (:palabras salida)
        verbo (first (filter #(= :ver (:concepto %)) palabras))
        numero (first (filter #(= :numero (:concepto %)) palabras))
        pregunta (last palabras)]
    (is (= "ulesh ra-sel kumesh nukorok ka" (:texto salida)))
    (is (every? :fuente-id palabras))
    (is (:palabra-id verbo))
    (is (= #{:prefijo.negacion :sufijo.pasado} (set (map :regla (:reglas verbo)))))
    (is (every? :regla-id (:reglas verbo)))
    (is (every? :palabra-id (:componentes numero)))
    (is (= (:fuente-id (bd/regla-info :kethari :particula.pregunta)) (:fuente-id pregunta)))
    (is (= :particula.pregunta (:regla pregunta)))))

(deftest cambios-de-lexico-y-reglas-se-aplican-sin-cambiar-codigo
  (sql! "INSERT INTO fuente (tipo, descripcion, fecha) VALUES ('decision', 'prueba-generador-kethari', '2026-11-27')")
  (sql! "UPDATE palabra SET forma = 'zora', fuente_id = (SELECT id FROM fuente WHERE descripcion = 'prueba-generador-kethari') WHERE lengua = 'kethari' AND concepto_id = (SELECT id FROM concepto WHERE clave = 'nave')")
  (sql! "UPDATE regla SET valor = 'ez', fuente_id = (SELECT id FROM fuente WHERE descripcion = 'prueba-generador-kethari') WHERE lengua = 'kethari' AND clave = 'sufijo.plural'")
  (let [salida (traducir "Vimos naves")
        nombre (second (:palabras salida))]
    (is (= "anir zoraez korok" (:texto salida)))
    (is (= (:fuente-id (bd/palabra-en :nave :kethari)) (:fuente-id nombre)))
    (is (= (:fuente-id (bd/regla-info :kethari :sufijo.plural))
           (:fuente-id (first (:reglas nombre))))))
  (sql! "UPDATE regla SET valor = 'VOS' WHERE lengua = 'kethari' AND clave = 'orden'")
  (is (= "thal parn anul" (:texto (traducir "Queremos paz"))))
  (sql! "UPDATE regla SET valor = 'SOV' WHERE lengua = 'kethari' AND clave = 'orden'")
  (sql! "UPDATE regla SET valor = 'numero,poseedor,sustantivo' WHERE lengua = 'kethari' AND clave = 'orden.poseedor.numero'")
  (is (= "kom ra-sel ulesh zoraez vin ka"
         (:texto (traducir "¿Cuándo llegan sus quince naves?")))))

(deftest no-inventa-equivalentes-ni-reglas-ausentes
  (bd/cargar-archivo! "data/senales_semana2.txt" "2026-11-27")
  (let [error (error-de #(traducir "¿Quieren nuestra tierra?"))]
    (is (= :generador (:fase error)))
    (is (= :palabra-desconocida (:tipo error)))
    (is (= :tierra (get-in error [:detalle :concepto]))))
  (sql! "DELETE FROM regla WHERE lengua = 'kethari' AND clave = 'particula.pregunta'")
  (is (= :regla-desconocida (:tipo (error-de #(traducir "¿Quieren paz?"))))))

(deftest arbol-incompleto-no-se-traduce-como-una-oracion-valida
  (let [base (arbol "Queremos paz")]
    (doseq [invalido [(assoc base :sujeto nil)
                      (assoc base :sujeto {})
                      (assoc base :objeto {})
                      (assoc base :tipo :pregunta-abierta)
                      (assoc base :interrogativo {:concepto :cuando :rol :tiempo})]]
      (let [error (error-de #(kethari/generar invalido))]
        (is (= :generador (:fase error)))
        (is (= :estructura-invalida (:tipo error)))))))
