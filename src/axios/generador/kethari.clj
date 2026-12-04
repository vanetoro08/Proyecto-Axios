(ns axios.generador.kethari
  "Generación de Kethari desde el árbol neutral (PP-22).
  El léxico, la flexión y los órdenes se consultan en la BD. Las decisiones
  D-004, D-013, D-018 y D-019 completan las reglas del manual."
  (:require [axios.bd :as bd]
            [axios.errores :as errores]
            [axios.generador.comun :as comun]
            [axios.generador.numeros :as numeros]
            [clojure.string :as str]))

(defn- error-configuracion [clave valor]
  (errores/error-de-fase :generador :regla-invalida
                         (str "La regla de Kethari '" (name clave) "' no se puede aplicar.")
                         {:lengua :kethari :clave clave :valor valor}))

(defn- claves-separadas
  "Lee una lista de nombres separados por comas sin expresiones regulares."
  [texto]
  (loop [cs (seq texto), actual [], partes []]
    (if-let [c (first cs)]
      (if (= c \,)
        (recur (next cs) [] (conj partes (keyword (str/trim (apply str actual)))))
        (recur (next cs) (conj actual c) partes))
      (conj partes (keyword (str/trim (apply str actual)))))))

(defn- flexionar
  "Conserva la palabra léxica y añade la procedencia de la regla aplicada."
  [token reglas clave concepto prefijo?]
  (let [marca (assoc (comun/token-regla :kethari clave concepto)
                     :forma (comun/regla reglas clave))]
    (-> token
        (update :forma #(if prefijo? (str (:forma marca) %) (str % (:forma marca))))
        (update :reglas (fnil conj []) marca))))

(defn- sustantivo
  [frase tiempo reglas interrogada?]
  (let [{:keys [concepto plural? cantidad poseedor]} frase
        ;; D-019: la cantidad prevalece sobre la terminación española.
        plural? (if interrogada? true (if (some? cantidad) (not= 1 cantidad) plural?))
        nombre (comun/palabra concepto :kethari)
        nombre (if plural? (flexionar nombre reglas :sufijo.plural :plural false) nombre)
        partes {:poseedor (when poseedor [(comun/pronombre poseedor :kethari tiempo reglas)])
                :numero (when (some? cantidad) [(numeros/generar cantidad :kethari)])
                :sustantivo [nombre]}
        orden-texto (comun/regla reglas :orden.poseedor.numero)
        orden (claves-separadas orden-texto)]
    (when-not (and (= 3 (count orden)) (= #{:poseedor :numero :sustantivo} (set orden)))
      (error-configuracion :orden.poseedor.numero orden-texto))
    (vec (mapcat partes orden))))

(defn- frase-nominal [frase tiempo reglas interrogada?]
  (case (:tipo frase)
    nil (if (nil? frase)
          []
          (errores/error-de-fase :generador :estructura-invalida
                                 "El árbol contiene una frase nominal sin tipo."
                                 {:lengua :kethari :frase frase}))
    :pronombre [(comun/pronombre frase :kethari tiempo reglas)]
    :sustantivo (sustantivo frase tiempo reglas interrogada?)
    (errores/error-de-fase :generador :estructura-invalida
                           "El árbol contiene una frase nominal desconocida."
                           {:lengua :kethari :frase frase})))

(defn- verbo [datos reglas]
  (let [{:keys [concepto tiempo negado?]} datos
        raiz (comun/palabra concepto :kethari)
        negado (if negado? (flexionar raiz reglas :prefijo.negacion :negacion true) raiz)]
    (case tiempo
      :pasado (flexionar negado reglas :sufijo.pasado :pasado false)
      :presente negado
      :futuro (flexionar negado reglas :sufijo.futuro :futuro false)
      (errores/error-de-fase :generador :estructura-invalida
                             "El árbol no indica un tiempo verbal conocido."
                             {:lengua :kethari :verbo datos}))))

(defn generar
  "Recibe el árbol del parser y devuelve texto y procedencia de sus palabras.
  En D-018, el grupo preguntado por cantidad se mueve junto al interrogativo
  y se retira de su posición normal para no escribirlo dos veces."
  [arbol]
  (when-not (= (= :pregunta-abierta (:tipo arbol)) (some? (:interrogativo arbol)))
    (errores/error-de-fase :generador :estructura-invalida
                           "El interrogativo no corresponde al tipo de oración."
                           (select-keys arbol [:tipo :interrogativo])))
  (when (and (nil? (:sujeto arbol)) (not= :sujeto (get-in arbol [:interrogativo :rol])))
    (errores/error-de-fase :generador :estructura-invalida
                           "El árbol no tiene sujeto."
                           {:lengua :kethari :arbol arbol}))
  (let [reglas (bd/reglas :kethari)
        {:keys [tipo interrogativo sujeto objeto]} arbol
        tiempo (get-in arbol [:verbo :tiempo])
        cantidad? (= :cantidad (:rol interrogativo))
        sobre (:sobre interrogativo)
        _ (when (and cantidad? (not (#{:sujeto :objeto} sobre)))
            (errores/error-de-fase :generador :estructura-invalida
                                   "El árbol no indica sobre qué sustantivo se pregunta la cantidad."
                                   {:lengua :kethari :interrogativo interrogativo}))
        pregunta? (case tipo
                    :afirmacion false
                    :pregunta-si-no true
                    :pregunta-abierta true
                    (errores/error-de-fase :generador :estructura-invalida
                                           "El árbol no indica un tipo de oración conocido."
                                           {:lengua :kethari :tipo tipo}))
        palabras-interrogativas
        (when interrogativo
          (into [(comun/palabra (:concepto interrogativo) :kethari)]
                (when cantidad? (frase-nominal (get arbol sobre) tiempo reglas true))))
        partes {\S (if (and cantidad? (= sobre :sujeto)) [] (frase-nominal sujeto tiempo reglas false))
                \O (if (and cantidad? (= sobre :objeto)) [] (frase-nominal objeto tiempo reglas false))
                \V [(verbo (:verbo arbol) reglas)]}
        orden (comun/regla reglas :orden)
        _ (when-not (and (= 3 (count orden)) (= #{\S \O \V} (set orden)))
            (error-configuracion :orden orden))
        centrales (vec (mapcat partes orden))
        con-interrogativa
        (if interrogativo
          (case (comun/regla reglas :posicion.interrogativa)
            "inicio" (into (vec palabras-interrogativas) centrales)
            "final" (into centrales palabras-interrogativas)
            (error-configuracion :posicion.interrogativa (comun/regla reglas :posicion.interrogativa)))
          centrales)
        tokens (cond-> con-interrogativa
                 pregunta? (conj (comun/token-regla :kethari :particula.pregunta :pregunta)))]
    (comun/resultado :kethari tokens)))
