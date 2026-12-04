# Expediente Axios

Traductor de preguntas en español a las dos lenguas de las señales AX-7: **Kethari** y **Ozh**.
Proyecto final de Procesadores de Lenguaje (UAM), escrito en **Clojure** y sin librerías de
traducción, de procesamiento de lenguaje ni generadores de analizadores.

## Requisitos

- Java 17 o superior
- [Clojure CLI](https://clojure.org/guides/install_clojure) (comando `clojure`)
- Git (lo usa el corredor de pruebas)

## Cómo ejecutar

```bash
# Traducir una pregunta
clojure -M:run traducir "¿Cuándo vendrán ustedes?"

# Ver la salida de cada fase (modo traza)
clojure -M:run traducir "¿Cuándo vendrán ustedes?" --traza

# Sin la pregunta, el programa la pide y se escribe en la consola
clojure -M:run traducir
clojure -M:run traducir --traza

# Cargar un archivo de señales o una corrección del manual (sin recompilar).
# La semana 1 ya entra sola al crear la BD (bitácora D-025).
clojure -M:run cargar data/senales_semana2.txt

# Ver lo que se ha traducido
clojure -M:run historial
clojure -M:run historial desde 2026-11-21

# Ver lo que el sistema sabe de una palabra (hoy o en una fecha)
clojure -M:run palabra vael
clojure -M:run palabra vael en 2026-11-21
```

La base de datos (`axios.db`) se crea sola la primera vez que se usa el programa, con los
scripts de `resources/bd/` y las señales de la semana 1. Si se actualiza el código, hay que
borrarla para que se cree de nuevo con las tablas nuevas:

```bash
rm axios.db                                        # Linux o macOS
Remove-Item axios.db -ErrorAction SilentlyContinue  # Windows (PowerShell)
```

### Tildes, ñ y signos en la consola

En Windows, el comando `clojure` daña las tildes, la ñ y los signos ¿ ¡ cuando la pregunta
va como argumento (llega `?Cu?ndo` en vez de `¿Cuándo`) y el lexer la rechaza. Para eso:

1. Abrir PowerShell y preparar solo la salida, para que se vean bien *ʔ*, *ü* y las tildes:
   `[Console]::OutputEncoding = [System.Text.Encoding]::UTF8`.
   No usar `chcp 65001`: cambia también la entrada y la consola deja de leer bien las tildes.
2. Escribir `clojure -M:run traducir` (o `clojure -M:run traducir --traza`) sin la pregunta,
   y escribirla cuando el programa la pida. El programa la lee con la codificación de la
   consola, así que llega completa.

Si la pregunta llega dañada, el programa lo avisa. En Linux basta con `export LANG=C.UTF-8`.

### Interfaz gráfica

```bash
clojure -M:gui
```

Abre una ventana con las mismas cuatro órdenes en pestañas: Traducir (con una casilla para la
traza), Historial, Palabra y Cargar señales, que abre un selector de archivos. La ventana no
tiene lógica propia: usa el mismo pipeline y la misma BD que la consola, y muestra el mismo
texto. Lo que se traduce en la ventana aparece en el historial de la consola y al revés. Como
la pregunta se escribe en la ventana y no pasa por la consola, las tildes, la ñ y los signos
llegan completos en cualquier sistema. Usa Swing, que viene con Java (bitácora D-033).

## Cómo correr las pruebas

```bash
clojure -X:test
```

Para recorrer E3 con ejemplos y una BD temporal:

```bash
clojure -M:demo
```

La demostración compara las mismas preguntas antes y después de cargar la semana 2,
muestra el árbol y las traducciones de un ejemplo con números, y conserva el rechazo
de una lengua junto con el resultado de la otra. Ver [el recorrido explicado](docs/recorrido-e3.md).

> **Estado actual:** los generadores y la conversión de números (PP-20 a PP-23) ya producen
> traducciones desde el árbol intermedio. Consultan palabras, reglas y señales en la BD,
> conservan su procedencia y reportan los equivalentes ausentes. La batería del pipeline
> ejecuta siempre los 40 pares completos contra una BD temporal con las dos semanas.
> Para reproducir las decisiones basadas en la semana 2 en la CLI, cargue primero ese archivo.
> La [guía de E3](docs/e3.md) explica los algoritmos, las pruebas y las precisiones de integración.

## Estructura

| Archivo | Qué hace | Responsable | Jira |
|---|---|---|---|
| `src/axios/normalizador.clj` | Minúsculas, tildes y ñ, signos, números en letras | Luisa | PP-12 |
| `src/axios/lexer.clj` | Autómata finito determinista, tokens con posición | Luisa | PP-13 |
| `src/axios/corrector.clj` | Levenshtein contra el vocabulario | Luisa | PP-14, PP-15 |
| `src/axios/morfologia.clj` | Raíz, persona, número y tiempo de los verbos | Luisa | PP-16 |
| `src/axios/parser.clj` | Parser descendente recursivo → árbol intermedio | Nicolas | PP-17 a PP-19 |
| `src/axios/generador/numeros.clj` | Números en Kethari y Ozh | Santiago | PP-20 |
| `src/axios/generador/comun.clj` | Selección léxica, pronombres y procedencia | Santiago | PP-21 |
| `src/axios/generador/kethari.clj` | Árbol → Kethari | Santiago | PP-21, PP-22 |
| `src/axios/generador/ozh.clj` | Árbol → Ozh | Santiago | PP-21, PP-23 |
| `src/axios/validador/kethari.clj` | Relee y valida Kethari | Jhojan | PP-25 |
| `src/axios/validador/ozh.clj` | Relee y valida Ozh | Jhojan | PP-26 |
| `src/axios/errores.clj` | Formato único de errores | Jhojan | PP-27, PP-28 |
| `src/axios/bd.clj` | SQLite: léxico, reglas, señales, historial, versiones | Vanessa | PP-29 a PP-33 |
| `src/axios/carga.clj` | Orden cargar: revisa las palabras de cada señal nueva (D-030) | Vanessa | PP-31 |
| `src/axios/core.clj` | Línea de comandos y modo traza | Vanessa | PP-34, PP-35 |
| `src/axios/gui.clj` | Interfaz gráfica (bonus) | Vanessa | PP-46 |
| `src/axios/pipeline.clj` | Conecta todas las fases | Todos (lidera Nicolas) | PP-36 |
| `resources/bd/esquema.sql` | Tablas de la BD | Vanessa | PP-29 |
| `resources/bd/manual_v07.sql` | Léxico y reglas del manual v0.7 | Vanessa | PP-29, PP-21 |
| `resources/bd/morfologia.sql` | Terminaciones, irregulares y verbos sin objeto del español | Luisa, Vanessa | PP-16, PP-29 |
| `resources/bd/vocabulario_es.sql` | Vocabulario español | Luisa | PP-14 |
| `resources/bd/sin_traduccion.sql` | Palabras del español sin traducción que el corrector no cambia (D-028) | Vanessa | PP-42 |
| `resources/bd/numeros_es.sql` | Números en letras del español, también en femenino (D-029, D-034) | Vanessa | PP-43, PP-47 |
| `resources/bd/pronombres_es.sql` | Persona y número de los pronombres del español (D-034) | Vanessa | PP-47 |
| `test/` | Pruebas automáticas y pares de prueba | Jhojan | PP-24 |
| `data/senales_semana1.txt` | Señales de la semana 1 (formato de Axios, D-002). Se cargan al crear la BD (D-025) | Vanessa | PP-41 |
| `data/senales_semana2.txt` | Señales de la semana 2 y la corrección de *teka*. Entran con `cargar` | — | — |

## Documentos

Los documentos del proyecto están en Google Docs:

- [Contratos entre fases](https://docs.google.com/document/d/12ZKKw4-0qtqQQiHC3ghMe7ijk7TvFg-91X0kjEhXxqs/edit): qué entrega cada fase a la siguiente (PP-9).
- [Bitácora de decisiones](https://docs.google.com/document/d/1lsEu1irdY4UQOmzy9O5XPX8r44hip66EEcX-PYUnFWY/edit): las decisiones fechadas, con sus pruebas (PP-39).
- [Memoria](https://docs.google.com/document/d/1ipZEPRhYu_g2Zcg28VQQTpGDncnheGfLw8TNmNKcn6g/edit): BNF, autómata, modelo de datos y análisis de errores (PP-38).

## Cómo trabajamos

Ver [`CONTRIBUTING.md`](CONTRIBUTING.md): una rama por tarea, la clave de Jira en cada commit
y entrada a `develop` por pull request.

## Uso de inteligencia artificial

Declarado en la [memoria](https://docs.google.com/document/d/1ipZEPRhYu_g2Zcg28VQQTpGDncnheGfLw8TNmNKcn6g/edit), sección 15, como pide el enunciado.
