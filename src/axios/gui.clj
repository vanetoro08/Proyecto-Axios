(ns axios.gui
  "Interfaz gráfica (criterio 25, bonus). Responsable: Vanessa (PP-46, D-033).

  Una ventana con las mismas cuatro órdenes de la consola: traducir (con la
  traza), historial, palabra y cargar. No tiene lógica propia: llama al mismo
  pipeline y a las mismas funciones de la BD, y muestra el mismo texto que la
  consola (axios.core/texto-resultado, texto-traza y texto-orden). Usa Swing,
  que viene con Java, así que no agrega ninguna dependencia.

  Uso:  clojure -M:gui"
  (:require [axios.core :as core]
            [axios.pipeline :as pipeline]
            [clojure.string :as str])
  (:import (java.awt BorderLayout Color Dimension FlowLayout Font GridLayout)
           (java.awt.event ActionListener)
           (javax.swing BorderFactory JButton JCheckBox JFileChooser JFrame
                        JLabel JPanel JScrollPane JTabbedPane JTextArea JTextField
                        SwingUtilities UIManager WindowConstants)
           (java.io File))
  (:gen-class))

;; ---------------------------------------------------------------------------
;; Acciones: lo que hace cada botón, sin nada de Swing (se prueban solas)
;; ---------------------------------------------------------------------------

(defn accion-traducir
  "Traduce la pregunta y la registra (una sola vez). Devuelve el resultado del
  pipeline, el texto que se muestra y, si se pidió, la traza."
  [pregunta traza?]
  (if (str/blank? pregunta)
    {:texto "Escriba una pregunta."}
    (let [r (pipeline/traducir pregunta)]
      {:resultado r
       :texto     (str (when traza? (core/texto-traza r))
                       (core/texto-resultado r))})))

(defn- vacio->nil [s]
  (when-not (str/blank? s) (str/trim s)))

(defn accion-historial
  "Lo mismo que historial [desde <fecha>]."
  [desde]
  (core/texto-orden (cond-> ["historial"]
                      (vacio->nil desde) (into ["desde" (str/trim desde)]))))

(defn accion-palabra
  "Lo mismo que palabra <término> [en <fecha>]."
  [termino fecha]
  (if (str/blank? termino)
    "Escriba una palabra en español, Kethari u Ozh."
    (core/texto-orden (cond-> ["palabra" (str/trim termino)]
                        (vacio->nil fecha) (into ["en" (str/trim fecha)])))))

(defn accion-cargar
  "Lo mismo que cargar <archivo>."
  [ruta]
  (core/texto-orden ["cargar" ruta]))

;; ---------------------------------------------------------------------------
;; Piezas de la ventana
;; ---------------------------------------------------------------------------

(def ^:private letra-texto (Font. Font/MONOSPACED Font/PLAIN 13))
(def ^:private letra-grande (Font. Font/DIALOG Font/BOLD 18))
(def ^:private verde (Color. 0x1B 0x7F 0x3B))
(def ^:private rojo (Color. 0xB0 0x24 0x24))

(defn- al-pulsar
  "Registra f como acción de un botón o de Enter en un campo."
  [componente f]
  (.addActionListener componente (reify ActionListener (actionPerformed [_ _] (f)))))

(defn- area-de-texto []
  (doto (JTextArea.)
    (.setEditable false)
    (.setLineWrap true)
    (.setWrapStyleWord true)
    (.setFont letra-texto)
    (.setBorder (BorderFactory/createEmptyBorder 6 8 6 8))))

(defn- en-ui
  "Corre f en el hilo de Swing."
  [f]
  (if (SwingUtilities/isEventDispatchThread) (f) (SwingUtilities/invokeLater f)))

(defn- trabajar
  "Corre `tarea` fuera del hilo de Swing, para que la ventana no se congele
  mientras se crea la BD o se carga un archivo, y entrega su resultado a
  `mostrar` en el hilo de Swing. Los botones quedan desactivados mientras tanto.
  Un error inesperado se muestra en el área de texto en vez de perderse."
  [botones area tarea mostrar]
  (doseq [b botones] (.setEnabled b false))
  (.setText area "Trabajando…")
  (future
    (let [r (try {:ok (tarea)}
                 (catch Throwable e {:error (or (ex-message e) (str e))}))]
      (en-ui (fn []
               (doseq [b botones] (.setEnabled b true))
               (if (contains? r :ok)
                 (mostrar (:ok r))
                 (.setText area (str "Error inesperado: " (:error r))))
               (.setCaretPosition area 0))))))

(defn- fila
  "Una fila de controles alineados a la izquierda."
  [& componentes]
  (let [p (JPanel. (FlowLayout. FlowLayout/LEFT 8 6))]
    (doseq [c componentes] (.add p c))
    p))

(defn- con-desplazamiento [area]
  (JScrollPane. area))

;; ---------------------------------------------------------------------------
;; Pestañas
;; ---------------------------------------------------------------------------

(defn- pestana-traducir []
  (let [campo     (JTextField. 36)
        traza     (JCheckBox. "Mostrar la traza (salida de cada fase)")
        boton     (JButton. "Traducir")
        estado    (doto (JLabel. " ") (.setFont letra-grande))
        kethari   (doto (JLabel. "Kethari: ") (.setFont letra-grande))
        ozh       (doto (JLabel. "Ozh: ") (.setFont letra-grande))
        area      (area-de-texto)
        resumen   (doto (JPanel. (GridLayout. 3 1 0 4))
                    (.setBorder (BorderFactory/createEmptyBorder 4 12 8 12))
                    (.add estado) (.add kethari) (.add ozh))
        mostrar   (fn [{:keys [resultado texto]}]
                    (.setText area texto)
                    (if-not resultado
                      (do (.setText estado " ") (.setText kethari "Kethari: ") (.setText ozh "Ozh: "))
                      (let [ok? (= :aprobada (:estado resultado))]
                        (doto estado
                          (.setText (if ok? "Aprobada: se transmite" "Rechazada: no se transmite"))
                          (.setForeground (if ok? verde rojo)))
                        ;; Rechazada: no sale nada; el motivo está en el texto de abajo (D-009).
                        (.setText kethari (str "Kethari: " (if ok? (get-in resultado [:traducciones :kethari :texto]) "(no se envió)")))
                        (.setText ozh (str "Ozh: " (if ok? (get-in resultado [:traducciones :ozh :texto]) "(no se envió)"))))))
        accion    (fn []
                    (let [pregunta (.getText campo)
                          traza?   (.isSelected traza)]
                      (trabajar [boton] area #(accion-traducir pregunta traza?) mostrar)))]
    (al-pulsar boton accion)
    (al-pulsar campo accion)
    (let [arriba (JPanel. (BorderLayout.))
          controles (doto (JPanel. (GridLayout. 2 1))
                      (.add (fila (JLabel. "Pregunta:") campo boton))
                      (.add (fila traza)))]
      (.add arriba controles BorderLayout/NORTH)
      (.add arriba resumen BorderLayout/CENTER)
      (doto (JPanel. (BorderLayout.))
        (.add arriba BorderLayout/NORTH)
        (.add (con-desplazamiento area) BorderLayout/CENTER)))))

(defn- pestana-historial []
  (let [desde (JTextField. 10)
        boton (JButton. "Ver historial")
        area  (area-de-texto)
        accion (fn []
                 (let [d (.getText desde)]
                   (trabajar [boton] area #(accion-historial d) #(.setText area %))))]
    (al-pulsar boton accion)
    (al-pulsar desde accion)
    (doto (JPanel. (BorderLayout.))
      (.add (fila (JLabel. "Desde (AAAA-MM-DD, opcional):") desde boton) BorderLayout/NORTH)
      (.add (con-desplazamiento area) BorderLayout/CENTER))))

(defn- pestana-palabra []
  (let [termino (JTextField. 16)
        fecha   (JTextField. 10)
        boton   (JButton. "Consultar")
        area    (area-de-texto)
        accion  (fn []
                  (let [t (.getText termino) f (.getText fecha)]
                    (trabajar [boton] area #(accion-palabra t f) #(.setText area %))))]
    (al-pulsar boton accion)
    (al-pulsar termino accion)
    (al-pulsar fecha accion)
    (doto (JPanel. (BorderLayout.))
      (.add (fila (JLabel. "Palabra:") termino
                  (JLabel. "En la fecha (AAAA-MM-DD, opcional):") fecha boton)
            BorderLayout/NORTH)
      (.add (con-desplazamiento area) BorderLayout/CENTER))))

(defn- pestana-cargar [^JFrame ventana]
  (let [boton (JButton. "Elegir archivo de señales…")
        area  (area-de-texto)
        accion (fn []
                 (let [elegir (JFileChooser. (File. (if (.isDirectory (File. "data")) "data" ".")))]
                   (when (= JFileChooser/APPROVE_OPTION (.showOpenDialog elegir ventana))
                     (let [ruta (.getPath (.getSelectedFile elegir))]
                       (trabajar [boton] area #(accion-cargar ruta) #(.setText area %))))))]
    (al-pulsar boton accion)
    (doto (JPanel. (BorderLayout.))
      (.add (fila boton (JLabel. "Archivos con líneas SENAL y CORRECCION, como data/senales_semana2.txt"))
            BorderLayout/NORTH)
      (.add (con-desplazamiento area) BorderLayout/CENTER))))

(defn crear-pestanas
  "Las cuatro pestañas. Se separa de la ventana para poder probarla sin pantalla."
  [ventana]
  (doto (JTabbedPane.)
    (.addTab "Traducir" (pestana-traducir))
    (.addTab "Historial" (pestana-historial))
    (.addTab "Palabra" (pestana-palabra))
    (.addTab "Cargar señales" (pestana-cargar ventana))))

(defn abrir-ventana
  "Crea y muestra la ventana. Al cerrarla termina el programa."
  []
  (try (UIManager/setLookAndFeel (UIManager/getSystemLookAndFeelClassName))
       (catch Exception _ nil))
  (let [ventana (JFrame. "Expediente Axios: traductor a Kethari y Ozh")]
    (doto ventana
      (.setDefaultCloseOperation WindowConstants/EXIT_ON_CLOSE)
      (.setContentPane (crear-pestanas ventana))
      (.setMinimumSize (Dimension. 760 520))
      (.setSize 980 680)
      (.setLocationRelativeTo nil)
      (.setVisible true))))

(defn -main [& _]
  (SwingUtilities/invokeLater abrir-ventana))
