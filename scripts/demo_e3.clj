;; Ejecutar desde la raíz: clojure -M:demo
;; Reutiliza las órdenes reales de la CLI y una BD temporal para poder repetirlo.
(require '[axios.bd :as bd]
         '[axios.core :as core])

(defn ejemplo [titulo pregunta traza?]
  (println "\n" titulo)
  (println (apply str (repeat (count titulo) \=)))
  (core/ejecutar (cond-> ["traducir" pregunta] traza? (conj "--traza"))))

(let [archivo (java.io.File/createTempFile "axios-demo-e3-" ".db")]
  (try
    (binding [bd/*ruta-bd* (.getPath archivo)]
      (println "Demostración de E3")
      (println "Se usa una BD temporal con las funciones reales del proyecto.")
      (println "La BD empieza con el manual 0.7 y las señales de la semana 1.")

      (ejemplo "1. Pregunta sin la señal del día 9"
               "¿A quién escuchan ustedes?" false)
      (println "Ozh usa mar: todavía no dispone de una pregunta semejante registrada.")

      (ejemplo "2. Tierra antes de la corrección"
               "¿Quieren nuestra tierra?" false)
      (println "El manual inicial todavía relaciona teka con tierra.")

      (println "\n3. Cargar la semana 2 sin cambiar el código")
      (core/ejecutar ["cargar" "data/senales_semana2.txt"])
      (ejemplo "4. Misma pregunta con evidencia nueva"
               "¿A quién escuchan ustedes?" false)
      (println "Ozh usa tho: copia la partícula de la señal del día 9 (D-008).")

      (ejemplo "5. Número y pasado con la salida de cada fase"
               "Quince naves llegaron" true)
      (println "15 = 2 * 6 + 3. Kethari escribe ra-sel; Ozh escribe ois-ulo.")

      (ejemplo "6. Orden de palabras y poseedor"
               "Ellos visitaron nuestro mundo" false)
      (println "Kethari: sujeto, poseedor, sustantivo, verbo.")
      (println "Ozh: marcador temporal, verbo, partícula, sujeto, sustantivo, poseedor.")
      (println "Nuestro usa anir en Kethari porque el verbo está en pasado (D-004).")

      (ejemplo "7. Tierra después de la corrección"
               "¿Quieren nuestra tierra?" false)
      (let [r (last (bd/historial))]
        (println "La traducción Ozh disponible se conserva en el historial:")
        (println (get-in r [:traducciones :ozh :texto])))
      (println "Teka ahora significa territorio reclamado. Se rechaza el envío completo (D-009).")
      (println "\nEntradas registradas en esta demostración:" (count (bd/historial))))
    (finally (.delete archivo))))
