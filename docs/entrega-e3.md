# Revisión e integración de E3

Esta propuesta completa los generadores y la conversión numérica sobre `develop`
en el commit base `16cdab667591eb7af50709206e17d83ceb3d60c8`. Los cambios se prepararon
localmente para revisar con el equipo antes de incorporarlos a la rama integrada.

## Descripción para el pull request

Título sugerido: **Completa E3 con números y generadores Kethari y Ozh**.

Los generadores devolvían la traducción fija de «¿Cuándo vendrán ustedes?» para
cualquier árbol, y la conversión numérica devolvía siempre 15. Ahora consultan el
léxico, las reglas y las señales de BD para traducir el árbol real. «Queremos paz»
produce `anul parn thal` y `lom mar ʔenka ilu`; los conceptos sin equivalente vigente
producen un rechazo explicado. Se conserva la procedencia de cada token y se intenta
generar ambas lenguas aunque una falle.

La batería integral ejecuta los 40 pares completos en una BD temporal con ambas
semanas. Se añaden pruebas específicas de números, generación, señales nuevas,
errores y recuperación de la procedencia desde una BD anterior. Los validadores
independientes no se modifican ni se reutilizan para generar.

## Archivos de E3 y cambios de integración

| Bloque | Archivos | Qué revisar |
|---|---|---|
| PP-20 | `generador/numeros.clj` y sus pruebas | Base 6/10, cero, límite 9999 y procedencia de todas las cifras. |
| PP-21 | `generador/comun.clj` y sus pruebas | Conceptos y pronombres, fuentes reales, selección de `anir`/`anul`. |
| PP-22 | `generador/kethari.clj` y sus pruebas | SOV, afijos, posesión, preguntas y desplazamiento de `kai`. |
| PP-23 | `generador/ozh.clj` y sus pruebas | VSO, partículas, señales semejantes, tiempo y frases nominales ambiguas. |
| BD | `bd.clj` y `esquema.sql` | Aridad opcional de `palabra-en`, consulta `regla-info` y tabla `traduccion_traza`. |
| Pipeline | `pipeline.clj` y `pipeline_test.clj` | Intentar ambas lenguas ante un error, rechazo global y ejecución de los 40 pares. |
| Documentación | `docs/e3.md`, `docs/recorrido-e3.md`, README y demo | Sección 9, uso de IA, ejemplos reproducibles y precisiones propuestas. |

## Coordinación con responsables

**Vanessa:** revisar las consultas nuevas y la conservación de procedencia. El
historial mantiene la lectura de los registros anteriores; la tabla nueva se crea
al abrir la BD. No se elimina ni reinicializa la BD del equipo.

**Nicolas:** revisar el contrato del árbol, especialmente `interrogativo.:sobre`
para preguntas de cantidad, y el comportamiento del pipeline ante el fallo de una
lengua. El resultado de la otra se conserva con su validación, aunque el envío
completo quede rechazado.

**Jhojan:** revisar las pruebas integrales y los nuevos casos contra los validadores.
Las pruebas de pipeline ya no tienen la excepción que ejecutaba solo P01 mientras
existían stubs. Los ejemplos de semana 2 se prueban cargando esa semana en la fixture.

**Equipo:** acordar las propuestas D-026 y D-027 incluidas en `docs/e3.md`, así como
sus códigos disponibles. La coincidencia temporal de las afirmaciones Ozh evita
copiar evidencia pasada a un ejemplo presente como P03; el desempate favorece la
señal más reciente dentro del mismo nivel. La procedencia completa se conserva como
EDN sin reemplazar las referencias léxicas existentes.

## Cómo revisar y comprobar

Validación local del 2026-11-27: **121 pruebas y 866 aserciones, sin fallos ni errores**.
La demostración también se ejecutó con éxito y conserva seis entradas en su BD temporal.

```powershell
git diff origin/develop...HEAD --stat
git diff origin/develop...HEAD -- src/axios/generador
clojure -X:test
clojure -M:demo
```

Si el equipo añadió commits a `develop`, actualizar primero esa referencia y revisar
los cambios concurrentes antes de integrar. El parche `E3-Axios.patch` corresponde
al commit base indicado arriba; debe comprobarse con `git apply --check` sobre esa
base antes de aplicarlo en otro checkout. El ZIP contiene el código completo.

`E3-Axios.bundle` conserva los commits de E3 para importarlos en otra copia del
repositorio. Con el archivo en la raíz de esa copia y el directorio de trabajo limpio:

```powershell
git fetch ./E3-Axios.bundle feature/PP-38-demo-e3:feature/PP-38-demo-e3
git switch feature/PP-38-demo-e3
git diff origin/develop...HEAD --stat
clojure -X:test
```

La rama agrupa los commits de las tareas de E3 y sus ajustes de integración. El
bundle requiere que la copia destino ya contenga el commit base indicado arriba;
una clonación del repositorio original incluye ese historial. La importación local
permite revisar y preparar el pull request conservando los commits.

Antes de la sustentación, integrar el texto de la sección 9 y la declaración de IA
en la memoria compartida, registrar las precisiones acordadas en la bitácora y
actualizar el contador final de pruebas del equipo. El release a `main` corresponde
al cierre conjunto del proyecto.
