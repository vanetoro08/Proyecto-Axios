(ns axios.generador.comun
  "Selección léxica y procedencia compartidas por los generadores (PP-21).
  Los conceptos del árbol son neutrales; todas las formas emitidas vienen de BD."
  (:require [axios.bd :as bd]
            [axios.errores :as errores]
            [clojure.string :as str]))

(defn regla
  "Lee una regla obligatoria sin inventar un valor si falta en la BD."
  [reglas clave]
  (let [valor (or (get reglas clave) (get reglas (name clave)))]
    (when (or (nil? valor) (and (string? valor) (str/blank? valor)))
      (errores/error-de-fase :generador :regla-desconocida
                             (str "Falta la regla '" (name clave) "' en la base de datos.")
                             {:regla clave}))
    valor))

(defn palabra
  "Busca la forma vigente de un concepto y conserva la versión léxica exacta."
  [concepto lengua]
  (when-not (keyword? concepto)
    (errores/error-de-fase :generador :estructura-invalida
                           "El árbol contiene una palabra sin concepto válido."
                           {:concepto concepto :lengua lengua}))
  (let [p (bd/palabra-en concepto lengua)]
    (errores/validar-concepto-en-lengua! concepto lengua p)
    (assoc p :concepto concepto)))

(defn token-regla
  "Una palabra funcional respaldada por una regla, sin fuente ficticia."
  [lengua clave concepto]
  (let [r (bd/regla-info lengua clave)]
    (regla {clave (:valor r)} clave)
    {:forma (:valor r) :concepto concepto :fuente-id (:fuente-id r)
     :regla-id (:regla-id r) :regla clave}))

(def ^:private conceptos-pronombre
  {[1 :singular] :yo, [2 :singular] :tu, [3 :singular] :el
   [1 :plural] :nosotros, [2 :plural] :ustedes, [3 :plural] :ellos})

(defn pronombre
  "Traduce persona/número. D-004 también se aplica al objeto y al poseedor."
  [frase lengua tiempo reglas]
  (when frase
    (let [concepto (get conceptos-pronombre [(:persona frase) (:numero frase)])]
      (when-not concepto
        (errores/error-de-fase :generador :estructura-invalida
                               "El árbol contiene un pronombre sin persona o número válidos."
                               {:pronombre frase}))
      (if (and (= lengua :kethari) (= concepto :nosotros))
        (let [clave (keyword (str "nosotros." (name tiempo)))
              forma (regla reglas clave)
              p (bd/palabra-en concepto lengua forma)]
          (errores/validar-concepto-en-lengua! concepto lengua p)
          (assoc p :concepto concepto :reglas [(token-regla lengua clave concepto)]))
        (palabra concepto lengua)))))

(defn resultado
  "Une los tokens sin puntuación y conserva todos sus respaldos para la traza."
  [lengua tokens]
  (let [palabras (vec (remove nil? tokens))]
    {:lengua lengua
     :texto (str/join " " (map :forma palabras))
     :palabras palabras}))
