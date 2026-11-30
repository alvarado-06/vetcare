-- =====================================================================
-- VetCare · usuario de la aplicación con privilegios mínimos
-- Ejecutar DESPUÉS de vetcare.sql, con una cuenta administradora (root).
--
-- 1. Reemplace CAMBIE_ESTA_CLAVE por una contraseña propia.
-- 2. Use esa misma contraseña en la variable de entorno VETCARE_DB_PASSWORD.
-- La contraseña real nunca se sube al repositorio (RNF-01).
-- =====================================================================
CREATE USER IF NOT EXISTS 'vetcare_app'@'localhost' IDENTIFIED BY 'CAMBIE_ESTA_CLAVE';
ALTER USER 'vetcare_app'@'localhost' IDENTIFIED BY 'CAMBIE_ESTA_CLAVE';
-- Sin DELETE: los registros se desactivan, no se borran (RN-11 y RN-14).
GRANT SELECT, INSERT, UPDATE ON vetcare.* TO 'vetcare_app'@'localhost';
FLUSH PRIVILEGES;
