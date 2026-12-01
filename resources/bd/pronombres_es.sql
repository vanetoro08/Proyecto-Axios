-- Persona y número de los pronombres del español (PP-47, bitácora D-034).
-- Antes estaban escritos en morfologia.clj (persona-de-pronombre) y en
-- parser.clj (nombre-pronombre). forma_aviso lleva tilde porque es texto para
-- mostrar, no una palabra que se compare. Fuente 7: vocabulario español.

INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'yo'), 1, 'singular', 'yo', 7);
INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'tu'), 2, 'singular', NULL, 7);
INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'usted'), 2, 'singular', 'usted', 7);
INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'el'), 3, 'singular', 'él', 7);
INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'el-pron'), 3, 'singular', NULL, 7);
INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'ella'), 3, 'singular', NULL, 7);
INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'nosotros'), 1, 'plural', 'nosotros', 7);
INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'ustedes'), 2, 'plural', 'ustedes', 7);
INSERT INTO pronombre_es (concepto_id, persona, numero, forma_aviso, fuente_id) VALUES ((SELECT id FROM concepto WHERE clave = 'ellos'), 3, 'plural', 'ellos', 7);
