(ns axios.normalizador
  "Normalizador del español (PP-12).
  Contrato: (normalizar texto) → {:original ... :texto ... :pregunta? ...}
  Responsable: Luisa (E1).
  Única fase donde se permite regex (solo para separar por espacios)."
  (:require [clojure.string :as str]
            [axios.bd :as bd]
            [axios.errores :as errores]))

;; ---------------------------------------------------------------------------
;; 1. Tildes y ñ (D-003)
;; ---------------------------------------------------------------------------

(def ^:private mapa-tildes
  {\á \a \é \e \í \i \ó \o \ú \u \ü \u
   \Á \a \É \e \Í \i \Ó \o \Ú \u \Ü \u
   \ñ \n \Ñ \n})

(defn- quitar-tildes [s]
  (apply str (map #(get mapa-tildes % %) s)))

;; ---------------------------------------------------------------------------
;; 2. Números en letras → cifras (hasta 9.999)
;; ---------------------------------------------------------------------------


(defn- tipo-de [nums palabra] (:tipo (get nums palabra)))
(defn- conector? [nums palabra]
  (= :conector (tipo-de nums palabra)))
      (+ total actual))))

;; Los signos pueden ir pegados a una palabra: "¿quince", "quince." o "quince?".
;; Se separan para reconocer el número y se vuelven a pegar igual.
(def ^:private signos-apertura #{\¿ \¡})
(def ^:private signos-cierre #{\? \! \. \,})

(defn- partir-signos
  "\"¿quince?\" → [\"¿\" \"quince\" \"?\"]"
  [t]
  (let [pre    (apply str (take-while signos-apertura t))
        resto  (subs t (count pre))
        n-suf  (count (take-while signos-cierre (reverse resto)))
        nucleo (subs resto 0 (- (count resto) n-suf))]
    [pre nucleo (subs resto (count nucleo))]))

(defn- grupo->palabras
  "Convierte un grupo de palabras numéricas en cifras. Una \"y\" al inicio o al
  final del grupo no es parte del número (\"paz y agua\", \"agua y dos naves\")."
    (when (and valor (> valor maximo))
      (errores/error-de-fase :normalizador :numero-fuera-de-rango
                             (str "Solo se aceptan cantidades hasta 9.999 (llegó " valor ").")
                             {:valor valor}))
    (let [palabras (vec (concat inicio (when valor [(str valor)]) final))]
      (-> palabras
          (update 0 #(str pre %))
          (update (dec (count palabras)) #(str % suf))))))

(defn- reemplazar-numeros-en-texto [texto]
          ;; Sigue el mismo número si no hay un signo entre las dos palabras
          (if (and grupo (str/blank? pre) (str/blank? (:suf grupo)))
            (recur (rest partes) res (-> grupo (update :nucleos conj nucleo) (assoc :suf suf)))
            (recur (rest partes) (cerrar res grupo) {:pre pre :nucleos [nucleo] :suf suf}))
          (recur (rest partes) (conj (cerrar res grupo) (str pre nucleo suf)) nil))
        (str/join " " (cerrar res grupo))))))

;; ---------------------------------------------------------------------------
;; 3. ¿Es pregunta? (D-006)
;; ---------------------------------------------------------------------------

(defn- es-pregunta?
  "Con ¿ o ?, o si la primera palabra es interrogativa según la BD."
  [texto-normalizado]
  (let [primera (some-> texto-normalizado str/trim (str/split #"\s+") first partir-signos second)]
    (boolean
     (or (str/includes? texto-normalizado "¿")
         (str/includes? texto-normalizado "?")
         (and (seq primera)
              (= :interrogativo (:categoria (bd/buscar-es primera))))))))

;; ---------------------------------------------------------------------------
;; 4. Punto de entrada
;; ---------------------------------------------------------------------------

(defn normalizar [texto]
  (cond
    (str/blank? texto)
    (errores/error-de-fase :normalizador :entrada-vacia "La pregunta está vacía.")

    (str/includes? texto "ʔ")
    (errores/error-de-fase :normalizador :texto-ozh
                           "El texto parece estar en Ozh; el sistema solo traduce desde el español.")

    :else
    (let [texto-norm (-> texto str/lower-case quitar-tildes reemplazar-numeros-en-texto)]
      {:original  texto
       :texto     texto-norm
       :pregunta? (es-pregunta? texto-norm)})))
