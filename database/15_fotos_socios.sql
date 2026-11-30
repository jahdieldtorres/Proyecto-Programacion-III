-- =====================================================================
-- ORIGEN · Script 15 · Fotos de los socios
-- Programación de Computadores III · Universidad Popular del Cesar
-- Motor: Oracle Autonomous Database (Always Free)
-- @author Jahdiel Torres
--
-- Le pone a cada uno de los 12 socios el nombre de su foto. Las fotos están
-- en images/partners. Va después del 14 (socios nuevos).
--
-- Cómo correrlo: Database Actions → SQL → pegar todo → "Ejecutar script" (F5).
-- Se puede volver a correr sin problema: solo actualiza el nombre de la foto.
-- =====================================================================

-- Almacenes
UPDATE PARTNERS SET IMAGE_FILE = 'automax-repuestos.jpg'        WHERE TAX_ID = '900123456-1';  -- AutoMax Repuestos
UPDATE PARTNERS SET IMAGE_FILE = 'repuestos-del-caribe.jpg'     WHERE TAX_ID = '900234567-2';  -- Repuestos del Caribe
UPDATE PARTNERS SET IMAGE_FILE = 'importadora-cesar.jpg'        WHERE TAX_ID = '900345678-3';  -- Importadora Cesar
UPDATE PARTNERS SET IMAGE_FILE = 'motopartes-valledupar.jpg'    WHERE TAX_ID = '900456789-4';  -- MotoPartes Valledupar
UPDATE PARTNERS SET IMAGE_FILE = 'almacen-nuevo-1.jpg'          WHERE TAX_ID = '900705005-5';  -- Autopartes 12 de Octubre
UPDATE PARTNERS SET IMAGE_FILE = 'almacen-nuevo-2.jpg'          WHERE TAX_ID = '900706006-6';  -- Llantas, Rines y Motos del Valle

-- Talleres
UPDATE PARTNERS SET IMAGE_FILE = 'taller-el-rapido.jpg'         WHERE TAX_ID = '900555444-7';  -- Taller El Rápido
UPDATE PARTNERS SET IMAGE_FILE = 'llantas-alineacion-cesar.jpg' WHERE TAX_ID = '900666555-8';  -- Llantas y Alineación Cesar
UPDATE PARTNERS SET IMAGE_FILE = 'taller-motor-diagnostico.jpg' WHERE TAX_ID = '900701001-1';  -- Mecánica y Diagnóstico Sicarare
UPDATE PARTNERS SET IMAGE_FILE = 'taller-electrico.jpg'         WHERE TAX_ID = '900702002-2';  -- Electroauto Villa Corelca
UPDATE PARTNERS SET IMAGE_FILE = 'taller-latoneria-pintura.jpg' WHERE TAX_ID = '900703003-3';  -- Latonería y Pintura Dangond
UPDATE PARTNERS SET IMAGE_FILE = 'taller-motos.jpg'             WHERE TAX_ID = '900704004-4';  -- Moto Taller Garupal

COMMIT;

-- Comprobación: los 12 socios deben salir con foto.
SELECT COMPANY_NAME, IMAGE_FILE FROM PARTNERS ORDER BY ID;
