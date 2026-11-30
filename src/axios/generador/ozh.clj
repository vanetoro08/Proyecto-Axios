(ns axios.generador.ozh
  "Generador de Ozh (PP-21 y PP-23). Recibe conceptos del árbol intermedio;
  consulta las formas, las reglas y las señales vigentes en la BD.
  La selección de partículas sigue D-008 y D-016. Para las afirmaciones se
  compara también el tiempo: una señal pasada no respalda una lectura presente.
  Dentro de cada nivel de semejanza se prefiere la señal más reciente.
  Una secuencia nominal puede admitir posesión u objeto pronominal. Si las
  particiones dan sujetos distintos, solo se copia la señal cuando una de ellas
  coincide con sujeto y objeto del árbol. Esto comprueba compatibilidad sintáctica;
  la transcripción sola no permite asegurar cuál fue la intención original."
  (:require [axios.bd :as bd]
            [axios.errores :as errores]
            [axios.generador.comun :as comun]
            [axios.generador.numeros :as numeros]
            [clojure.string :as str]))

(defn- estructura-invalida! [mensaje detalle]
  (errores/error-de-fase :generador :estructura-invalida mensaje detalle))

(defn- posicion
  "Coloca un elemento según la regla que se leyó de la BD."
  [reglas clave elementos añadido antes despues]
  (let [valor (comun/regla reglas clave)]
    (cond
      (= antes valor) (concat añadido elementos)
      (= despues valor) (concat elementos añadido)
      :else (estructura-invalida!
             (str "No se reconoce la posición de la regla '" (name clave) "'.")
             {:regla clave :valor valor}))))

(defn- frase-nominal [frase tiempo reglas]
  (when (and frase (not (#{:pronombre :sustantivo} (:tipo frase))))
    (estructura-invalida! "El árbol contiene una frase nominal sin tipo válido."
                         {:frase frase}))
  (case (:tipo frase)
    nil []
    :pronombre [(comun/pronombre frase :ozh tiempo reglas)]
    :sustantivo
    (let [principal (concat (when (some? (:cantidad frase))
                              [(numeros/generar (:cantidad frase) :ozh)])
                            [(comun/palabra (:concepto frase) :ozh)])
          poseedor (when (:poseedor frase)
                     [(comun/pronombre (:poseedor frase) :ozh tiempo reglas)])]
      (if poseedor
        (posicion reglas :posicion.poseedor principal poseedor "antes" "despues")
        principal))
    (estructura-invalida! "El árbol contiene una frase nominal desconocida."
                         {:frase frase})))

(defn- palabras-de [texto]
  ;; Tokenización mínima de las señales, propia y sin expresiones regulares.
  (loop [cs (seq texto), actual [], palabras []]
    (if-let [c (first cs)]
      (if (Character/isWhitespace ^char c)
        (recur (rest cs) [] (cond-> palabras (seq actual) (conj (apply str actual))))
        (recur (rest cs) (conj actual c) palabras))
      (cond-> palabras (seq actual) (conj (apply str actual))))))

(defn- cortar-literal [texto separador]
  (when-not (str/blank? separador)
    (loop [desde 0, partes []]
      (if-let [i (str/index-of texto separador desde)]
        (recur (+ i (count separador)) (conj partes (subs texto desde i)))
        (conj partes (subs texto desde))))))

(defn- formas-de [conceptos]
  (into #{} (keep #(some-> (bd/palabra-en % :ozh) :forma)) conceptos))

(defn- sustantivo-en-bd? [forma]
  (boolean
   (some (fn [{:keys [lengua significado]}]
           (and (= :ozh lengua)
                (= :sustantivo (:categoria (bd/buscar-es significado)))))
         (:significados (bd/palabra-info forma nil)))))

(defn- contexto-senales [reglas]
  {:reglas reglas
   ;; La caché dura una sola generación: una carga posterior se ve de inmediato.
   :sustantivo? (memoize sustantivo-en-bd?)
   :pronombres (formas-de [:yo :tu :el :nosotros :ustedes :ellos])
   :interrogativos (formas-de [:que :cuando :donde :cuantos :quien])
   :digitos (formas-de [:cero :uno :dos :tres :cuatro :cinco :seis :siete :ocho :nueve])
   :particulas (into #{} (map #(comun/regla reglas %))
                     [:particula.pregunta.defecto :particula.afirmacion.pasado
                      :particula.afirmacion.terceros :particula.afirmacion.participantes])})

(defn- numero-en-senal? [forma {:keys [reglas digitos]}]
  (when forma
    (let [partes (cortar-literal forma (comun/regla reglas :numeros.separador))]
      (and (seq partes) (every? digitos partes)))))

(defn- frase-nominal-en-senal?
  "Reconoce una SN completa, no un prefijo: pronombre, o cantidad opcional,
  sustantivo y poseedor opcional según las posiciones guardadas en la BD."
  [tokens {:keys [reglas pronombres sustantivo?] :as contexto}]
  (if (= 1 (count tokens))
    (or (pronombres (first tokens)) (sustantivo? (first tokens)))
    (let [posicion-poseedor (comun/regla reglas :posicion.poseedor)
          tokens (cond
                   (and (= "antes" posicion-poseedor) (pronombres (first tokens)))
                   (subvec tokens 1)
                   (and (= "despues" posicion-poseedor) (pronombres (peek tokens)))
                   (pop tokens)
                   :else tokens)
          tokens (if (numero-en-senal? (first tokens) contexto) (subvec tokens 1) tokens)]
      (and (= 1 (count tokens)) (sustantivo? (first tokens))))))

(defn- particiones-en-senal
  "Enumera los análisis completos SN_sujeto [SN_objeto]. Mantiene las dos
  lecturas de un pronombre después del sustantivo: poseedor u objeto."
  [cuerpo contexto]
  (vec
   (for [corte (range 1 (inc (count cuerpo)))
         :let [sujeto (subvec cuerpo 0 corte)
               objeto (subvec cuerpo corte)]
         :when (and (frase-nominal-en-senal? sujeto contexto)
                    (or (empty? objeto) (frase-nominal-en-senal? objeto contexto)))]
     {:sujeto sujeto :objeto objeto})))

(defn- mismo-sujeto?
  "La coincidencia del objeto ayuda a resolver una SN ambigua. Con sujeto
  unívoco se conserva D-016: el objeto puede ser distinto del registrado."
  [senal sujeto objeto]
  (let [particiones (:particiones senal)
        sujetos (set (map :sujeto particiones))]
    (or (some #(and (= sujeto (:sujeto %)) (= objeto (:objeto %))) particiones)
        (and (= 1 (count sujetos)) (contains? sujetos sujeto)))))

(defn- analizar-senal
  "Extrae solamente lo necesario para comparar una señal Ozh. Las formas de
  los marcadores, el prefijo y las partículas proceden de la BD. La señal del
  día 4 no marca tiempo: la partícula de pasado de D-016 permite reconocerla
  como evidencia pasada, sin copiarla a una afirmación presente (D-012)."
  [senal {:keys [reglas interrogativos particulas] :as contexto}]
  (let [tokens (palabras-de (:transcripcion senal))
        [tiempo resto] (cond
                         (= (first tokens) (comun/regla reglas :marcador.pasado))
                         [:pasado (rest tokens)]
                         (= (first tokens) (comun/regla reglas :marcador.futuro))
                         [:futuro (rest tokens)]
                         :else [nil tokens])
        resto (if (= (first resto) (comun/regla reglas :negacion)) (rest resto) resto)
        verbo (first resto)
        prefijo (comun/regla reglas :prefijo.pregunta)
        pregunta? (and verbo (str/starts-with? verbo prefijo))
        raiz (if pregunta? (subs verbo (count prefijo)) verbo)
        particula (second resto)
        cuerpo (vec (drop 2 resto))
        interrogativo (when (interrogativos (peek cuerpo)) (peek cuerpo))
        cuerpo (if interrogativo (pop cuerpo) cuerpo)]
    (when (and (not (str/blank? raiz)) (particulas particula))
      {:id (:id senal) :dia (:dia senal) :fuente-id (:fuente-id senal)
       :pregunta? (boolean pregunta?) :raiz raiz :particula particula
       :interrogativo interrogativo
       :tiempo (or tiempo
                   (when (= particula (comun/regla reglas :particula.afirmacion.pasado)) :pasado)
                   :presente)
       :particiones (particiones-en-senal cuerpo contexto)})))

(defn- clave-afirmacion [{:keys [sujeto verbo]}]
  (cond
    (= :pasado (:tiempo verbo)) :particula.afirmacion.pasado
    (and (= :pronombre (:tipo sujeto)) (#{1 2} (:persona sujeto)))
    :particula.afirmacion.participantes
    :else :particula.afirmacion.terceros))

(defn- elegir-particula [arbol raiz sujeto objeto interrogativo reglas]
  (let [contexto (contexto-senales reglas)
        senales (->> (bd/senales :ozh)
                     (keep #(analizar-senal % contexto))
                     (sort-by (juxt :dia :id) #(compare %2 %1)))
        pregunta? (not= :afirmacion (:tipo arbol))
        disponibles (filter #(= pregunta? (:pregunta? %)) senales)
        mismo-verbo? #(= raiz (:raiz %))
        misma-interrogativa? #(= interrogativo (:interrogativo %))
        elegida (if pregunta?
                  (or (when interrogativo
                        (first (filter #(and (mismo-verbo? %) (misma-interrogativa? %)) disponibles)))
                      (first (filter mismo-verbo? disponibles))
                      (when interrogativo (first (filter misma-interrogativa? disponibles))))
                  (first (filter #(and (mismo-verbo? %)
                                       (mismo-sujeto? % sujeto objeto)
                                       (= (get-in arbol [:verbo :tiempo]) (:tiempo %)))
                                 disponibles)))
        clave (if pregunta? :particula.pregunta.defecto (clave-afirmacion arbol))]
    (if elegida
      {:forma (:particula elegida) :concepto :particula
       :fuente-id (:fuente-id elegida) :senal-id (:id elegida)}
      (comun/token-regla :ozh clave :particula))))

(defn- verbo-de [arbol]
  (let [raiz (comun/palabra (get-in arbol [:verbo :concepto]) :ozh)]
    (if (= :afirmacion (:tipo arbol))
      raiz
      (let [prefijo (comun/token-regla :ozh :prefijo.pregunta :pregunta)]
        (-> raiz
            (assoc :forma (str (:forma prefijo) (:forma raiz)))
            (assoc :componentes [prefijo raiz]))))))

(defn- ordenar-oracion [reglas grupos]
  (let [orden (seq (comun/regla reglas :orden))]
    (when-not (and (= 3 (count orden)) (= #{\V \S \O} (set orden)))
      (estructura-invalida! "La regla de orden de Ozh debe contener V, S y O una vez."
                           {:regla :orden :valor (apply str orden)}))
    (mapcat grupos orden)))

(defn generar
  "Traduce un árbol a Ozh y conserva el respaldo de cada forma. No inventa
  equivalentes ni partículas: devuelve un error de fase si falta un dato."
  [{:keys [tipo sujeto objeto verbo interrogativo] :as arbol}]
  (when-not (#{:afirmacion :pregunta-si-no :pregunta-abierta} tipo)
    (estructura-invalida! "El árbol no tiene un tipo de oración válido." {:tipo tipo}))
  (when-not (#{:pasado :presente :futuro} (:tiempo verbo))
    (estructura-invalida! "El árbol no tiene un tiempo verbal válido." {:verbo verbo}))
  (when-not (keyword? (:concepto verbo))
    (estructura-invalida! "El árbol no tiene un concepto verbal válido." {:verbo verbo}))
  (when-not (= (= :pregunta-abierta tipo) (some? interrogativo))
    (estructura-invalida! "El interrogativo no corresponde al tipo de oración."
                         {:tipo tipo :interrogativo interrogativo}))
  (when (and interrogativo (not (keyword? (:concepto interrogativo))))
    (estructura-invalida! "El árbol no tiene un concepto interrogativo válido."
                         {:interrogativo interrogativo}))
  (when (and (nil? sujeto) (not= :sujeto (:rol interrogativo)))
    (estructura-invalida! "El árbol no tiene sujeto." {:arbol arbol}))
  (let [reglas (bd/reglas :ozh)
        tiempo (:tiempo verbo)
        sujeto-tokens (vec (frase-nominal sujeto tiempo reglas))
        objeto-tokens (vec (frase-nominal objeto tiempo reglas))
        interrogativo-token (when interrogativo (comun/palabra (:concepto interrogativo) :ozh))
        raiz (:forma (comun/palabra (:concepto verbo) :ozh))
        particula (elegir-particula arbol raiz (mapv :forma sujeto-tokens) (mapv :forma objeto-tokens)
                                   (:forma interrogativo-token) reglas)
        grupo-verbal (posicion reglas :posicion.particula [(verbo-de arbol)]
                                [particula] "antes.verbo" "despues.verbo")
        grupo-verbal (if (:negado? verbo)
                       (posicion reglas :posicion.negacion grupo-verbal
                                 [(comun/token-regla :ozh :negacion :negacion)]
                                 "antes.verbo" "despues.verbo")
                       grupo-verbal)
        oracion (ordenar-oracion reglas {\V grupo-verbal \S sujeto-tokens \O objeto-tokens})
        oracion (if interrogativo-token
                  (posicion reglas :posicion.interrogativa oracion
                            [interrogativo-token] "inicio" "final")
                  oracion)
        marcador (case tiempo
                   :pasado (comun/token-regla :ozh :marcador.pasado :pasado)
                   :futuro (comun/token-regla :ozh :marcador.futuro :futuro)
                   nil)]
    (comun/resultado :ozh (if marcador
                           (posicion reglas :posicion.marcador oracion [marcador] "inicio" "final")
                           oracion))))
