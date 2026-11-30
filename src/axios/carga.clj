(ns axios.carga
  "Orden cargar con revisión de las palabras de cada señal nueva (PP-31,
  bitácora D-030). Responsable: Vanessa.

  bd/cargar-archivo! guarda las señales y las correcciones. Después, cada señal
  nueva con transcripción se lee con el validador de su voz, que reconoce las
  palabras del manual con sus sufijos, prefijos y números. Las que no reconoce
  se anotan sin significado y se reportan: no se deduce nada de la salida del
  decodificador, y nunca se compara la señal Kethari con la Ozh de la misma
  noche, porque no son traducciones una de la otra (enunciado, sección 1).
  La revisión va después de cargar todo el archivo, para que una corrección
  del mismo archivo ya cuente."
  (:require [axios.bd :as bd]
            [axios.validador.kethari :as kethari]
            [axios.validador.ozh :as ozh]
            [clojure.string :as str]))

(def ^:private validadores
  {"kethari" kethari/validar
   "ozh"     ozh/validar})

(defn- palabra-del-mensaje
  "Los validadores escriben la palabra entre comillas simples:
  \"Palabra no reconocida en Kethari: 'vresh'.\""
  [mensaje]
  (let [i (str/index-of mensaje "'")
        j (str/last-index-of mensaje "'")]
    (when (and i j (< i j))
      (subs mensaje (inc i) j))))

(defn- revisar
  "Lee una señal nueva con el validador de su voz. Anota las palabras que no
  reconoce y devuelve lo que hay que reportar. Una señal sin transcripción o de
  voz desconocida (día 6) no se revisa: no aporta léxico."
  [{:keys [id linea dia voz transcripcion]}]
  (when-let [validar (and transcripcion (validadores voz))]
    (let [{:keys [errores]} (validar transcripcion)
          desconocida?      #(= :palabra-desconocida (:tipo %))
          formas            (vec (distinct (keep #(when (desconocida? %)
                                                    (palabra-del-mensaje (:mensaje %)))
                                                 errores)))]
      (when (seq formas)
        (bd/registrar-palabras-desconocidas! id voz formas))
      {:linea linea :dia dia :voz voz
       :formas formas
       :otros (mapv :mensaje (remove desconocida? errores))})))

(defn cargar
  "Carga un archivo (bd/cargar-archivo!) y revisa las señales nuevas.
  Devuelve lo mismo que bd/cargar-archivo! y además:
    :desconocidas [{:linea :dia :voz :forma}]  palabras que no están en el manual
    :avisos       [{:linea :dia :voz :mensaje}] señales que no cumplen las reglas
                                                del manual (se guardan igual)"
  ([ruta] (cargar ruta nil))
  ([ruta fecha]
   (let [r          (if fecha
                      (bd/cargar-archivo-con-nuevas! ruta fecha)
                      (bd/cargar-archivo-con-nuevas! ruta))
         revisiones (keep revisar (:nuevas r))]
     (assoc (dissoc r :nuevas)
            :desconocidas (vec (for [{:keys [linea dia voz formas]} revisiones
                                     forma formas]
                                 {:linea linea :dia dia :voz voz :forma forma}))
            :avisos       (vec (for [{:keys [linea dia voz otros]} revisiones
                                     mensaje otros]
                                 {:linea linea :dia dia :voz voz :mensaje mensaje}))))))
