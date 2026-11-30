-- Palabras del español que el sistema conoce pero que no tienen traducción en el manual
-- (bitácora D-028). Todas estaban a distancia 1 de una palabra del léxico, y el corrector
-- las cambiaba por ella: "plantas" → "planetas", "tienen" → "vienen", "hoy" → "soy".
-- Al estar aquí, el corrector las trata como válidas y no las toca; después el parser las
-- rechaza como palabra desconocida y explica por qué (D-014). Es lo mismo que la D-017 hizo
-- con "le" y "les". La lista salió de probar el corrector con palabras comunes: solo entran
-- las que de verdad se cambiaban por otra.

INSERT INTO fuente (id, tipo, descripcion, fecha)
VALUES (9, 'decision', 'Bitácora D-028: palabras del español sin traducción', '2026-11-29');

INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('al', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('ave', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('aves', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('cielo', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('cielos', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('cierra', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('coma', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('cuanta', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('cuanto', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('cuna', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('del', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('doy', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('esa', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('ese', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('eso', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('estos', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('hoy', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('llena', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('lleva', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('llevan', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('llevar', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('luego', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('luna', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('mando', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('mano', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('manos', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('mas', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('mes', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('mudo', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('ni', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('pan', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('par', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('perro', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('pez', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('planta', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('plantas', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('quieran', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('quieto', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('rio', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('sierra', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('sierras', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('sin', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('sino', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('sol', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('solos', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('tan', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('tengo', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('tiene', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('tienen', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('tienes', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vean', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vez', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vista', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('visto', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vive', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vos', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vosotros', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('voz', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vuestra', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vuestras', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vuestro', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('vuestros', 9);
INSERT INTO espanol_sin_traduccion (forma, fuente_id) VALUES ('ya', 9);
