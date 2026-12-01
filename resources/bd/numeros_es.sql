-- Números en letras del español (bitácora D-029). Antes estaban escritos en
-- normalizador.clj; el enunciado (5.2 y 5.5) pide que el léxico en español viva en la BD.
-- Sin tildes ni ñ (D-003). Fuente 7: vocabulario español.

INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('cero', 0, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('uno', 1, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('dos', 2, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('tres', 3, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('cuatro', 4, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('cinco', 5, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('seis', 6, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('siete', 7, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('ocho', 8, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('nueve', 9, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('diez', 10, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('once', 11, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('doce', 12, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('trece', 13, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('catorce', 14, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('quince', 15, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('dieciseis', 16, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('diecisiete', 17, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('dieciocho', 18, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('diecinueve', 19, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veinte', 20, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintiuno', 21, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintidos', 22, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintitres', 23, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veinticuatro', 24, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veinticinco', 25, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintiseis', 26, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintisiete', 27, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintiocho', 28, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintinueve', 29, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('treinta', 30, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('cuarenta', 40, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('cincuenta', 50, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('sesenta', 60, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('setenta', 70, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('ochenta', 80, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('noventa', 90, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('cien', 100, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('ciento', 100, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('doscientos', 200, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('trescientos', 300, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('cuatrocientos', 400, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('quinientos', 500, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('seiscientos', 600, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('setecientos', 700, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('ochocientos', 800, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('novecientos', 900, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('mil', 1000, 'mil', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('y', NULL, 'conector', 7);

-- Formas femeninas y apocopadas (PP-47, D-034). "Nave" es femenino, así que
-- "doscientas naves" y "veintiuna naves" son las formas correctas en español.
-- "veintiun" es "veintiún" sin tilde.
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintiun', 21, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('veintiuna', 21, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('doscientas', 200, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('trescientas', 300, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('cuatrocientas', 400, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('quinientas', 500, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('seiscientas', 600, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('setecientas', 700, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('ochocientas', 800, 'valor', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('novecientas', 900, 'valor', 7);
-- "un" y "una" valen 1 solo después de la "y" de un número ("treinta y una
-- naves"). En cualquier otro lugar son artículos y no pasan al árbol (D-011).
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('un', 1, 'uno-tras-y', 7);
INSERT INTO numero_es (forma, valor, tipo, fuente_id) VALUES ('una', 1, 'uno-tras-y', 7);
