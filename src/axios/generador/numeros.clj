(ns axios.generador.numeros
  "Conversión de cantidades de 0 a 9.999. Responsable: Santiago (PP-20).
  La base, el separador y las formas de las cifras se consultan en la BD.
  Cada número conserva el respaldo de todas las cifras que lo componen."
  (:require [axios.bd :as bd]
            [axios.errores :as errores]
            [axios.generador.comun :as comun]
            [clojure.string :as str]))

(def ^:private conceptos-cifras
  "Conceptos neutrales del contrato, sin formas de las lenguas de destino."
  [:cero :uno :dos :tres :cuatro :cinco :seis :siete :ocho :nueve])

(defn- comprobar-numero! [n]
  (when-not (integer? n)
    (errores/error-de-fase :generador :numero-invalido
                          "La cantidad debe ser un número entero."
                          {:numero n}))
  (when-not (<= 0 n 9999)
    (errores/error-de-fase :generador :numero-fuera-de-rango
                          "La cantidad debe estar entre 0 y 9.999."
                          {:numero n :minimo 0 :maximo 9999})))

(defn- regla! [reglas clave lengua]
  (let [valor (get reglas clave)]
    (when-not (and (string? valor) (not (str/blank? valor)))
      (errores/error-de-fase :generador :regla-ausente
                            "Falta una regla numérica vigente en la base de datos."
                            {:lengua lengua :regla clave}))
    valor))

(defn- cifras-en-base [n base]
  (if (zero? n)
    [0]
    (loop [restante n, cifras ()]
      (if (zero? restante)
        (vec cifras)
        (recur (quot restante base) (conj cifras (mod restante base)))))))

(defn- componente [cifra lengua]
  (let [concepto (nth conceptos-cifras (int cifra))
        palabra  (bd/palabra-en concepto lengua)]
    (when-not (and (string? (:forma palabra))
                   (not (str/blank? (:forma palabra)))
                   (some? (:fuente-id palabra)))
      (errores/error-de-fase :generador :palabra-desconocida
                            "Una cifra no tiene equivalente vigente con fuente en la lengua de destino."
                            {:lengua lengua :concepto concepto :cifra cifra}))
    (assoc palabra :concepto concepto)))

(defn generar
  "Devuelve el token de una cantidad y las palabras de BD que la respaldan.
  :fuente-id identifica la primera cifra; :componentes y :fuentes-id
  conservan todos los respaldos cuando las cifras tienen fuentes distintas."
  [n lengua]
  (comprobar-numero! n)
  (when-not (#{:kethari :ozh} lengua)
    (errores/error-de-fase :generador :lengua-invalida
                          "La lengua de destino no está soportada."
                          {:lengua lengua}))
  (let [reglas     (bd/reglas lengua)
        valor-base (regla! reglas :numeros.base lengua)
        base       (parse-long valor-base)
        separador  (regla! reglas :numeros.separador lengua)]
    (when-not (and base (<= 2 base (count conceptos-cifras)))
      (errores/error-de-fase :generador :regla-invalida
                            "La base numérica no puede representarse con los conceptos de cifras disponibles."
                            {:lengua lengua :regla :numeros.base :valor valor-base}))
    (let [componentes (mapv #(componente % lengua) (cifras-en-base n base))]
      {:forma       (str/join separador (map :forma componentes))
       :concepto    :numero
       :fuente-id   (:fuente-id (first componentes))
       :fuentes-id  (vec (distinct (map :fuente-id componentes)))
       :reglas      [(comun/token-regla lengua :numeros.base :base-numerica)
                     (comun/token-regla lengua :numeros.separador :separador-numerico)]
       :componentes componentes})))

(defn en-kethari
  "Representación textual de una cantidad en Kethari."
  [n]
  (:forma (generar n :kethari)))

(defn en-ozh
  "Representación textual de una cantidad en Ozh."
  [n]
  (:forma (generar n :ozh)))
