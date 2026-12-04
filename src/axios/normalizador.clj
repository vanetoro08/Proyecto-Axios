(ns axios.normalizador
  "Normalizador del español (PP-12).
  Contrato: (normalizar texto) → {:original ... :texto ... :pregunta? ...}
  Responsable: Luisa (E1).
  Única fase donde se permite regex: para separar por espacios y para quitar el
  punto de miles de una cifra (\"9.999\")."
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

(def ^:private maximo 9999)

;; Las palabras de los números (cero..novecientos, "mil" y la "y") están en la
;; tabla numero_es de la BD, no en el código (D-029). `nums` es lo que devuelve
;; (bd/numeros-es): {"quince" {:valor 15 :tipo :valor} ...}.

(defn- tipo-de [nums palabra] (:tipo (get nums palabra)))

(defn- conector? [nums palabra]
  (= :conector (tipo-de nums palabra)))

(defn- numerico?
  "¿La palabra es parte de un número? \"un\" y \"una\" (tipo :uno-tras-y) solo
  lo son justo después de la \"y\" de un número que ya empezó: en \"treinta y
  una naves\" valen 1; en \"una nave\" o en \"paz y una nave\" son artículos
  (D-011, D-034)."
  [nums palabra grupo]
  (if (= :uno-tras-y (tipo-de nums palabra))
    (let [nucleos (:nucleos grupo)]
      (boolean (and (conector? nums (peek nucleos))
                    (some #(not (conector? nums %)) nucleos))))
    (contains? nums palabra)))

(defn- numero-en-letras->valor
  "\"dos mil quince\" → 2015. \"mil\" solo vale 1000."
  [nums palabras]
  (loop [palabras palabras total 0 actual 0]
    (if-let [p (first palabras)]
      (case (tipo-de nums p)
        :mil      (recur (rest palabras) (+ total (* (:valor (get nums p)) (if (zero? actual) 1 actual))) 0)
        :conector (recur (rest palabras) total actual)
        :uno-tras-y (recur (rest palabras) total (+ actual 1))
        (recur (rest palabras) total (+ actual (:valor (get nums p)))))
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
  [nums {:keys [pre nucleos suf]}]
  (let [y?     (partial conector? nums)
        inicio (take-while y? nucleos)
        resto  (drop-while y? nucleos)
        final  (take-while y? (reverse resto))
        medio  (drop-last (count final) resto)
        valor  (when (seq medio) (numero-en-letras->valor nums medio))]
    (when (and valor (> valor maximo))
      (errores/error-de-fase :normalizador :numero-fuera-de-rango
                             (str "Solo se aceptan cantidades hasta 9.999 (llegó " valor ").")
                             {:valor valor}))
    (let [palabras (vec (concat inicio (when valor [(str valor)]) final))]
      (-> palabras
          (update 0 #(str pre %))
          (update (dec (count palabras)) #(str % suf))))))

(defn- sin-punto-de-miles
  "\"9.999\" → \"9999\" y \"2.015\" → \"2015\": en español el punto separa los
  miles (el enunciado escribe 9.999). Solo si el punto separa grupos de tres
  cifras; cualquier otra cosa queda igual (D-034)."
  [nucleo]
  (if (re-matches #"\d{1,3}(\.\d{3})+" nucleo)
    (str/replace nucleo "." "")
    nucleo))

(defn- reemplazar-numeros-en-texto [texto]
  (let [nums   (bd/numeros-es)
        partes (->> (str/split texto #"\s+")
                    (remove str/blank?)
                    (map partir-signos)
                    (map (fn [[pre nucleo suf]] [pre (sin-punto-de-miles nucleo) suf])))
        cerrar (fn [res grupo] (if grupo (into res (grupo->palabras nums grupo)) res))]
    (loop [partes partes, res [], grupo nil]
      (if-let [[pre nucleo suf] (first partes)]
        (if (numerico? nums nucleo grupo)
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
