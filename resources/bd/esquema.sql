-- Esquema de la base de datos de Axios (PP-29).
-- Basado en docs/contratos.md, sección "Base de datos".
-- Se ejecuta cada vez que arranca el programa: IF NOT EXISTS evita que falle
-- si las tablas ya existen.
-- Cambios frente al contrato: fuente.tipo acepta también 'decision', para las
-- reglas que salen de la bitácora (D-004, D-007, D-008, D-013, D-016), y
-- 'espanol', para el vocabulario español del corrector (PP-14), que no viene
-- del manual. También se agregan la tabla verbo_sin_objeto (D-020) y la
-- columna pregunta.avisos, para que el historial muestre cómo se interpretó
-- cada pregunta.

CREATE TABLE IF NOT EXISTS fuente (
  id          INTEGER PRIMARY KEY,
  tipo        TEXT NOT NULL CHECK (tipo IN ('manual','correccion','senal','decision','espanol')),
  descripcion TEXT NOT NULL,
  fecha       TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS concepto (
  id        INTEGER PRIMARY KEY,
  clave     TEXT NOT NULL UNIQUE,
  categoria TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS palabra (
  id             INTEGER PRIMARY KEY,
  concepto_id    INTEGER NOT NULL REFERENCES concepto(id),
  lengua         TEXT NOT NULL CHECK (lengua IN ('es','kethari','ozh')),
  forma          TEXT NOT NULL,
  fuente_id      INTEGER NOT NULL REFERENCES fuente(id),
  vigente_desde  TEXT NOT NULL,
  vigente_hasta  TEXT
);

CREATE TABLE IF NOT EXISTS regla (
  id            INTEGER PRIMARY KEY,
  lengua        TEXT NOT NULL CHECK (lengua IN ('kethari','ozh')),
  clave         TEXT NOT NULL,
  valor         TEXT NOT NULL,
  fuente_id     INTEGER NOT NULL REFERENCES fuente(id),
  vigente_desde TEXT NOT NULL,
  vigente_hasta TEXT
);

CREATE TABLE IF NOT EXISTS morfologia_es (
  id          INTEGER PRIMARY KEY,
  terminacion TEXT NOT NULL,
  conjugacion TEXT NOT NULL,
  tiempo      TEXT NOT NULL,
  persona     INTEGER NOT NULL,
  numero      TEXT NOT NULL
);

-- Verbos que no llevan objeto (D-020). Se guarda el infinitivo y no el
-- concepto, porque "estar" comparte concepto con "ser" (mi / ha) y "ser" sí
-- puede llevar un complemento ("¿Es él una criatura?").
CREATE TABLE IF NOT EXISTS verbo_sin_objeto (
  id         INTEGER PRIMARY KEY,
  infinitivo TEXT NOT NULL UNIQUE,
  fuente_id  INTEGER NOT NULL REFERENCES fuente(id)
);

CREATE TABLE IF NOT EXISTS verbo_irregular (
  id         INTEGER PRIMARY KEY,
  forma      TEXT NOT NULL,
  infinitivo TEXT NOT NULL,
  tiempo     TEXT NOT NULL,
  persona    INTEGER NOT NULL,
  numero     TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS senal (
  id            INTEGER PRIMARY KEY,
  dia           INTEGER NOT NULL,
  voz           TEXT NOT NULL,
  transcripcion TEXT,
  salida        TEXT NOT NULL,
  fuente_id     INTEGER NOT NULL REFERENCES fuente(id)
);

CREATE TABLE IF NOT EXISTS pregunta (
  id          INTEGER PRIMARY KEY,
  fecha       TEXT NOT NULL,
  original    TEXT NOT NULL,
  normalizado TEXT,
  arbol       TEXT,
  estado      TEXT NOT NULL CHECK (estado IN ('aprobada','rechazada')),
  explicacion TEXT,
  avisos      TEXT               -- lista de avisos en EDN (D-006, D-010, D-015, D-017, D-023)
);

CREATE TABLE IF NOT EXISTS correccion (
  id          INTEGER PRIMARY KEY,
  pregunta_id INTEGER NOT NULL REFERENCES pregunta(id),
  original    TEXT NOT NULL,
  corregida   TEXT NOT NULL,
  distancia   INTEGER NOT NULL,
  pos_inicio  INTEGER NOT NULL,
  pos_fin     INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS traduccion (
  id          INTEGER PRIMARY KEY,
  pregunta_id INTEGER NOT NULL REFERENCES pregunta(id),
  lengua      TEXT NOT NULL CHECK (lengua IN ('kethari','ozh')),
  texto       TEXT,
  valida      INTEGER NOT NULL,
  errores     TEXT
);

CREATE TABLE IF NOT EXISTS traduccion_palabra (
  traduccion_id INTEGER NOT NULL REFERENCES traduccion(id),
  palabra_id    INTEGER NOT NULL REFERENCES palabra(id),
  orden         INTEGER NOT NULL
);

-- El respaldo completo conserva también números compuestos y reglas. La unión
-- léxica anterior se mantiene para compatibilidad con el historial existente.
CREATE TABLE IF NOT EXISTS traduccion_traza (
  traduccion_id INTEGER PRIMARY KEY REFERENCES traduccion(id),
  palabras      TEXT NOT NULL
);

-- Palabras del español que no tienen traducción en el manual (D-028). Solo sirven
-- para que el corrector no las cambie por una palabra del léxico.
CREATE TABLE IF NOT EXISTS espanol_sin_traduccion (
  id        INTEGER PRIMARY KEY,
  forma     TEXT NOT NULL UNIQUE,
  fuente_id INTEGER NOT NULL REFERENCES fuente(id)
);

-- Palabras de los números en español, para que el normalizador convierta
-- "dos mil quince" en 2015 sin tener el léxico en el código (D-029).
-- tipo: 'valor' (cero..novecientos), 'mil' (multiplica por 1000), 'conector' ("y").
CREATE TABLE IF NOT EXISTS numero_es (
  id        INTEGER PRIMARY KEY,
  forma     TEXT NOT NULL UNIQUE,
  valor     INTEGER,
  tipo      TEXT NOT NULL CHECK (tipo IN ('valor','mil','conector','uno-tras-y')),
  fuente_id INTEGER NOT NULL REFERENCES fuente(id)
);

-- Palabras de una señal que no están en el manual (D-030). Se guardan sin
-- significado: no se deduce de la salida del decodificador. La orden cargar las
-- reporta y la orden palabra las muestra.
CREATE TABLE IF NOT EXISTS senal_palabra_desconocida (
  id       INTEGER PRIMARY KEY,
  senal_id INTEGER NOT NULL REFERENCES senal(id),
  lengua   TEXT NOT NULL CHECK (lengua IN ('kethari','ozh')),
  forma    TEXT NOT NULL,
  UNIQUE (senal_id, forma)
);

-- Persona y número de cada pronombre español (PP-47, D-034). Antes estaban en
-- morfologia.clj y parser.clj. forma_aviso es como se nombra un sujeto deducido
-- en los avisos ("Se interpretó 'llegan' como 'ustedes llegan'", D-010); solo
-- la tiene un pronombre por cada persona y número.
CREATE TABLE IF NOT EXISTS pronombre_es (
  id          INTEGER PRIMARY KEY,
  concepto_id INTEGER NOT NULL UNIQUE REFERENCES concepto(id),
  persona     INTEGER NOT NULL CHECK (persona IN (1, 2, 3)),
  numero      TEXT NOT NULL CHECK (numero IN ('singular', 'plural')),
  forma_aviso TEXT,
  fuente_id   INTEGER NOT NULL REFERENCES fuente(id)
);
