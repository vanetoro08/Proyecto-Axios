# Recorrido de una traducción en E3

E3 transforma un árbol de conceptos en dos textos. Para entenderlo, empieza por
«Quince naves llegaron». Este ejemplo permite ver números, plural, sujeto nominal,
orden de palabras y pasado en una sola oración.

Ejecuta `clojure -M:demo` desde la raíz. La demostración usa una base temporal y las
órdenes reales de la CLI. Puedes repetirla sin cambiar el historial de `axios.db`.

## Qué recibe tu código

Las fases anteriores convierten «Quince naves llegaron» en esta información del
árbol (se omiten los avisos para mostrar los campos que usa E3):

```clojure
{:tipo :afirmacion
 :interrogativo nil
 :sujeto {:tipo :sustantivo
          :concepto :nave
          :plural? true
          :cantidad 15
          :poseedor nil}
 :verbo {:concepto :venir
         :tiempo :pasado
         :negado? false}
 :objeto nil}
```

`llegar` y `venir` comparten el concepto `:venir` del manual. E3 recibe el valor 15,
porque el normalizador ya convirtió la palabra «quince». El parser ya determinó que
las naves son el sujeto; los generadores no vuelven a adivinarlo.

## Cómo se forma el número

`numeros/generar` consulta la base en BD. Para Kethari divide 15 entre 6:

| Paso | Operación | Resultado |
|---|---|---|
| 1 | 15 dividido entre 6 | Cociente 2, residuo 3 |
| 2 | 2 dividido entre 6 | Cociente 0, residuo 2 |
| 3 | Leer residuos en orden inverso | Cifras 2, 3 |
| 4 | Consultar conceptos `:dos` y `:tres` | `ra`, `sel` |
| 5 | Unir con el separador de BD | `ra-sel` |

Para Ozh la base es 10: las cifras son 1 y 5, cuyas formas son `ois` y `ulo`.
El resultado es `ois-ulo`. Las formas, la base y el separador se consultan en SQLite.

## Cómo se forma Kethari

El sujeto contiene cantidad y sustantivo. La cantidad 15 exige plural, así que se
consulta `kum` y se añade el sufijo `esh`: `ra-sel kumesh`. No hay objeto. El verbo
`:venir` se consulta como `vin` y el pasado añade `ok`: `vinok`. El orden de BD es
SOV y los grupos vacíos se omiten:

```text
Sujeto            Objeto    Verbo
ra-sel kumesh     vacío     vinok

ra-sel kumesh vinok
```

Los afijos se concatenan a la raíz; el guion solo une cifras de un número.

## Cómo se forma Ozh

El sustantivo no lleva sufijo de plural: el sujeto es `ois-ulo gor`. La raíz verbal
es `sur` y no cambia con el tiempo. El pasado coloca `ʔoka` al inicio. El generador
no encuentra una afirmación del mismo verbo, sujeto y tiempo: la señal del día 3 es
futura. Aplica entonces la regla de pasado de D-016 y selecciona `zi`.

```text
Tiempo    Verbo    Partícula    Sujeto
ʔoka      sur      zi           ois-ulo gor

ʔoka sur zi ois-ulo gor
```

Después los validadores independientes vuelven a leer ambos textos. El pipeline
solo aprueba la traducción si los dos la reconocen y guarda el resultado.

## Qué cambia al cargar la semana 2

La demostración ejecuta «¿A quién escuchan ustedes?» dos veces:

| Momento | Ozh | Motivo |
|---|---|---|
| Solo semana 1 | `ʔanem mar shavi wis` | No existe una pregunta semejante; usa el valor por defecto de BD. |
| Tras cargar semana 2 | `ʔanem tho shavi wis` | Encuentra la señal del día 9 con el mismo verbo e interrogativo y copia `tho`. |

El código es el mismo en ambas ejecuciones. La evidencia disponible en BD cambió.
Para preguntas, el orden de búsqueda es mismo verbo e interrogativo, mismo verbo,
mismo interrogativo y, finalmente, valor por defecto.

También se ejecuta «¿Quieren nuestra tierra?» antes y después de la carga. Antes,
`teka` representa tierra. Después, la corrección cierra ese significado y lo sustituye
por territorio reclamado. El generador Kethari falla con una explicación; Ozh todavía
puede producir `ʔalom mar shavi mak ʔenka`. El pipeline conserva ese resultado en el
historial y rechaza el envío conjunto, conforme D-009.

## Cómo explicar tu responsabilidad en la sustentación

Puedes empezar con esta descripción y desarrollarla usando el ejemplo:

> Mi parte recibe el árbol que construye el parser y produce Kethari y Ozh. Consulta
> el vocabulario y las reglas en SQLite, convierte las cantidades según la base de
> cada lengua y conserva el respaldo de las palabras generadas. Los validadores de
> otra fase comprueban el texto antes de aprobarlo.

Conviene dominar tres recorridos: «Quince naves llegaron» para números y pasado,
«Ellos visitaron nuestro mundo» para orden y posesión, y «¿A quién escuchan ustedes?»
para interrogativos y evidencia. En el segundo, `nuestro` utiliza `anir` por el pasado
en Kethari, aunque sea un poseedor. En el tercero, debes poder señalar la señal del
día 9 que respalda `tho`.

La [guía de implementación](e3.md) contiene el texto de la sección 9 de la memoria,
la declaración de uso de IA y las precisiones propuestas para la bitácora.
