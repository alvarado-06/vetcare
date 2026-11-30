-- =====================================================================
-- VetCare · Clínica Veterinaria Huellitas
-- Script de creación de la base de datos (MySQL 8.0 / 8.4)
-- Proyecto 2 · Avance 2 · ISB-32 Programación Avanzada
--
-- Ejecución desde cero (borra y vuelve a crear la base de datos):
--   mysql -u root -p < database/vetcare.sql
-- o abrir el archivo en MySQL Workbench y ejecutarlo completo (rayo).
--
-- Todos los datos de prueba son ficticios. Las citas de prueba se crean
-- con fechas relativas al día en que se ejecuta el script, para que la
-- agenda y el panel de indicadores siempre muestren datos del día.
-- =====================================================================

DROP DATABASE IF EXISTS vetcare;
CREATE DATABASE vetcare CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE vetcare;

-- ---------------------------------------------------------------------
-- 1. Seguridad: roles y usuarios
-- ---------------------------------------------------------------------
CREATE TABLE rol (
    id_rol        TINYINT      NOT NULL AUTO_INCREMENT,
    nombre        VARCHAR(20)  NOT NULL,
    descripcion   VARCHAR(150) NOT NULL,
    CONSTRAINT pk_rol PRIMARY KEY (id_rol),
    CONSTRAINT uq_rol_nombre UNIQUE (nombre),
    CONSTRAINT ck_rol_nombre CHECK (nombre IN ('ADMINISTRADOR', 'RECEPCIONISTA', 'VETERINARIO'))
);

CREATE TABLE usuario (
    id_usuario       INT          NOT NULL AUTO_INCREMENT,
    id_rol           TINYINT      NOT NULL,
    nombre_usuario   VARCHAR(30)  NOT NULL,
    contrasena_hash  CHAR(60)     NOT NULL COMMENT 'Hash BCrypt; la contraseña nunca se guarda en texto plano (RNF-01)',
    nombre           VARCHAR(60)  NOT NULL,
    apellidos        VARCHAR(80)  NOT NULL,
    correo           VARCHAR(120) NOT NULL,
    activo           BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_creacion   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_usuario PRIMARY KEY (id_usuario),
    CONSTRAINT uq_usuario_nombre_usuario UNIQUE (nombre_usuario),
    CONSTRAINT uq_usuario_correo UNIQUE (correo),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol),
    CONSTRAINT ck_usuario_nombre_usuario CHECK (nombre_usuario REGEXP '^[a-z0-9._]{4,30}$'),
    CONSTRAINT ck_usuario_correo CHECK (correo REGEXP '^[^@ ]+@[^@ ]+\\.[^@ ]+$')
);

-- Perfil profesional del usuario con rol Veterinario (relación 1:1, RF-03)
CREATE TABLE veterinario (
    id_veterinario     INT          NOT NULL AUTO_INCREMENT,
    id_usuario         INT          NOT NULL,
    codigo_colegiado   VARCHAR(15)  NOT NULL,
    especialidad       VARCHAR(60)  NOT NULL,
    CONSTRAINT pk_veterinario PRIMARY KEY (id_veterinario),
    CONSTRAINT uq_veterinario_usuario UNIQUE (id_usuario),
    CONSTRAINT uq_veterinario_colegiado UNIQUE (codigo_colegiado),
    CONSTRAINT fk_veterinario_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
);

-- ---------------------------------------------------------------------
-- 2. Clientes y pacientes
-- ---------------------------------------------------------------------
CREATE TABLE propietario (
    id_propietario   INT          NOT NULL AUTO_INCREMENT,
    identificacion   VARCHAR(12)  NOT NULL,
    nombre           VARCHAR(60)  NOT NULL,
    apellidos        VARCHAR(80)  NOT NULL,
    telefono         CHAR(8)      NOT NULL,
    correo           VARCHAR(120) NOT NULL,
    direccion        VARCHAR(200) NOT NULL,
    activo           BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_registro   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_propietario PRIMARY KEY (id_propietario),
    CONSTRAINT uq_propietario_identificacion UNIQUE (identificacion),
    CONSTRAINT uq_propietario_correo UNIQUE (correo),
    -- RN-12: identificación de 9 a 12 dígitos, teléfono de 8 dígitos y correo con formato válido
    CONSTRAINT ck_propietario_identificacion CHECK (identificacion REGEXP '^[0-9]{9,12}$'),
    CONSTRAINT ck_propietario_telefono CHECK (telefono REGEXP '^[0-9]{8}$'),
    CONSTRAINT ck_propietario_correo CHECK (correo REGEXP '^[^@ ]+@[^@ ]+\\.[^@ ]+$')
);

CREATE TABLE especie (
    id_especie  SMALLINT    NOT NULL AUTO_INCREMENT,
    nombre      VARCHAR(40) NOT NULL,
    activo      BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_especie PRIMARY KEY (id_especie),
    CONSTRAINT uq_especie_nombre UNIQUE (nombre)
);

-- La raza depende de la especie (Labrador -> Perro). Se separa en su propia
-- tabla para eliminar la dependencia transitiva mascota -> raza -> especie (3FN).
CREATE TABLE raza (
    id_raza     SMALLINT    NOT NULL AUTO_INCREMENT,
    id_especie  SMALLINT    NOT NULL,
    nombre      VARCHAR(60) NOT NULL,
    activo      BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_raza PRIMARY KEY (id_raza),
    CONSTRAINT uq_raza_especie_nombre UNIQUE (id_especie, nombre),
    CONSTRAINT fk_raza_especie FOREIGN KEY (id_especie) REFERENCES especie (id_especie)
);

CREATE TABLE mascota (
    id_mascota        INT           NOT NULL AUTO_INCREMENT,
    id_propietario    INT           NOT NULL,
    id_raza           SMALLINT      NOT NULL,
    nombre            VARCHAR(40)   NOT NULL,
    sexo              CHAR(1)       NOT NULL COMMENT 'M = macho, H = hembra',
    fecha_nacimiento  DATE          NULL     COMMENT 'Puede desconocerse en animales rescatados',
    peso_kg           DECIMAL(5,2)  NOT NULL COMMENT 'Último peso registrado (se actualiza con cada atención, RN-08)',
    color             VARCHAR(40)   NOT NULL,
    activo            BOOLEAN       NOT NULL DEFAULT TRUE,
    fecha_registro    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_mascota PRIMARY KEY (id_mascota),
    CONSTRAINT fk_mascota_propietario FOREIGN KEY (id_propietario) REFERENCES propietario (id_propietario),
    CONSTRAINT fk_mascota_raza FOREIGN KEY (id_raza) REFERENCES raza (id_raza),
    CONSTRAINT ck_mascota_sexo CHECK (sexo IN ('M', 'H')),
    -- RN-13: peso mayor que 0 y hasta 150 kg. La fecha de nacimiento no futura se valida
    -- en la capa de servicio, porque MySQL no admite CURDATE() dentro de un CHECK.
    CONSTRAINT ck_mascota_peso CHECK (peso_kg > 0 AND peso_kg <= 150)
);
CREATE INDEX ix_mascota_nombre ON mascota (nombre);

-- ---------------------------------------------------------------------
-- 3. Catálogo de servicios
-- ---------------------------------------------------------------------
CREATE TABLE servicio (
    id_servicio         SMALLINT      NOT NULL AUTO_INCREMENT,
    nombre              VARCHAR(60)   NOT NULL,
    descripcion         VARCHAR(200)  NOT NULL,
    duracion_minutos    SMALLINT      NOT NULL,
    precio_referencia   DECIMAL(10,2) NOT NULL,
    activo              BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_servicio PRIMARY KEY (id_servicio),
    CONSTRAINT uq_servicio_nombre UNIQUE (nombre),
    CONSTRAINT ck_servicio_duracion CHECK (duracion_minutos BETWEEN 15 AND 540),
    CONSTRAINT ck_servicio_precio CHECK (precio_referencia >= 0)
);

-- ---------------------------------------------------------------------
-- 4. Proceso principal: citas, bitácora y atención
-- ---------------------------------------------------------------------
CREATE TABLE cita (
    id_cita              INT          NOT NULL AUTO_INCREMENT,
    id_mascota           INT          NOT NULL,
    id_veterinario       INT          NOT NULL,
    id_servicio          SMALLINT     NOT NULL,
    id_usuario_registro  INT          NOT NULL COMMENT 'Usuario que agendó la cita',
    fecha_hora_inicio    DATETIME     NOT NULL,
    fecha_hora_fin       DATETIME     NOT NULL COMMENT 'Inicio + duración del servicio al momento de agendar',
    motivo               VARCHAR(200) NOT NULL,
    estado               VARCHAR(12)  NOT NULL DEFAULT 'PROGRAMADA',
    reprogramaciones     TINYINT      NOT NULL DEFAULT 0,
    motivo_cancelacion   VARCHAR(200) NULL,
    fecha_registro       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_cita PRIMARY KEY (id_cita),
    CONSTRAINT fk_cita_mascota FOREIGN KEY (id_mascota) REFERENCES mascota (id_mascota),
    CONSTRAINT fk_cita_veterinario FOREIGN KEY (id_veterinario) REFERENCES veterinario (id_veterinario),
    CONSTRAINT fk_cita_servicio FOREIGN KEY (id_servicio) REFERENCES servicio (id_servicio),
    CONSTRAINT fk_cita_usuario_registro FOREIGN KEY (id_usuario_registro) REFERENCES usuario (id_usuario),
    -- RN-10: solo los estados de la Tabla 8
    CONSTRAINT ck_cita_estado CHECK (estado IN ('PROGRAMADA', 'CONFIRMADA', 'EN_ATENCION', 'ATENDIDA', 'CANCELADA', 'NO_ASISTIO')),
    CONSTRAINT ck_cita_rango CHECK (fecha_hora_fin > fecha_hora_inicio),
    -- RN-02: inicio en intervalos de 30 minutos, entre 8:00 y 17:00
    CONSTRAINT ck_cita_intervalo CHECK (MINUTE(fecha_hora_inicio) IN (0, 30) AND SECOND(fecha_hora_inicio) = 0),
    CONSTRAINT ck_cita_horario CHECK (TIME(fecha_hora_inicio) >= '08:00:00' AND TIME(fecha_hora_fin) <= '17:00:00'
                                      AND DATE(fecha_hora_fin) = DATE(fecha_hora_inicio)),
    -- RN-07: máximo dos reprogramaciones
    CONSTRAINT ck_cita_reprogramaciones CHECK (reprogramaciones BETWEEN 0 AND 2),
    -- RN-06: una cita cancelada debe tener un motivo de al menos 10 caracteres
    CONSTRAINT ck_cita_cancelacion CHECK (estado <> 'CANCELADA' OR (motivo_cancelacion IS NOT NULL AND CHAR_LENGTH(TRIM(motivo_cancelacion)) >= 10))
);
-- Índices para las búsquedas de la agenda y la validación de choques (RN-03 y RN-04)
CREATE INDEX ix_cita_veterinario_inicio ON cita (id_veterinario, fecha_hora_inicio);
CREATE INDEX ix_cita_mascota_inicio ON cita (id_mascota, fecha_hora_inicio);
CREATE INDEX ix_cita_estado_inicio ON cita (estado, fecha_hora_inicio);

-- Bitácora de cambios de estado (RF-17)
CREATE TABLE historial_estado_cita (
    id_historial      INT          NOT NULL AUTO_INCREMENT,
    id_cita           INT          NOT NULL,
    id_usuario        INT          NOT NULL,
    estado_anterior   VARCHAR(12)  NULL COMMENT 'NULL cuando la cita se crea',
    estado_nuevo      VARCHAR(12)  NOT NULL,
    fecha_hora        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    comentario        VARCHAR(200) NOT NULL,
    CONSTRAINT pk_historial_estado_cita PRIMARY KEY (id_historial),
    CONSTRAINT fk_historial_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita),
    CONSTRAINT fk_historial_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario),
    CONSTRAINT ck_historial_estado_anterior CHECK (estado_anterior IS NULL OR estado_anterior IN
        ('PROGRAMADA', 'CONFIRMADA', 'EN_ATENCION', 'ATENDIDA', 'CANCELADA', 'NO_ASISTIO')),
    CONSTRAINT ck_historial_estado_nuevo CHECK (estado_nuevo IN
        ('PROGRAMADA', 'CONFIRMADA', 'EN_ATENCION', 'ATENDIDA', 'CANCELADA', 'NO_ASISTIO'))
);
CREATE INDEX ix_historial_cita_fecha ON historial_estado_cita (id_cita, fecha_hora);

-- Atención veterinaria: como máximo una por cita (UNIQUE id_cita)
CREATE TABLE atencion (
    id_atencion             INT           NOT NULL AUTO_INCREMENT,
    id_cita                 INT           NOT NULL,
    diagnostico             VARCHAR(500)  NOT NULL,
    tratamiento             VARCHAR(500)  NULL,
    peso_kg                 DECIMAL(5,2)  NOT NULL,
    temperatura_c           DECIMAL(4,1)  NOT NULL,
    observaciones           VARCHAR(500)  NULL,
    fecha_proximo_control   DATE          NULL,
    fecha_registro          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_atencion PRIMARY KEY (id_atencion),
    CONSTRAINT uq_atencion_cita UNIQUE (id_cita),
    CONSTRAINT fk_atencion_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita),
    CONSTRAINT ck_atencion_diagnostico CHECK (CHAR_LENGTH(TRIM(diagnostico)) > 0),
    -- RN-13
    CONSTRAINT ck_atencion_peso CHECK (peso_kg > 0 AND peso_kg <= 150),
    CONSTRAINT ck_atencion_temperatura CHECK (temperatura_c BETWEEN 30 AND 45)
);

-- ---------------------------------------------------------------------
-- 5. Disparadores: protegen el historial clínico y la bitácora aunque
--    alguien intente borrar datos directamente en la base (RN-14, RF-17).
-- ---------------------------------------------------------------------
DELIMITER $$
CREATE TRIGGER trg_atencion_no_eliminar
BEFORE DELETE ON atencion
FOR EACH ROW
BEGIN
    SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RN-14: una atención registrada no puede eliminarse porque forma parte del historial clínico.';
END$$

CREATE TRIGGER trg_historial_no_eliminar
BEFORE DELETE ON historial_estado_cita
FOR EACH ROW
BEGIN
    SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'RF-17: la bitácora de estados de una cita no puede eliminarse.';
END$$
DELIMITER ;

-- =====================================================================
-- 6. Datos de prueba (ficticios)
-- =====================================================================
INSERT INTO rol (id_rol, nombre, descripcion) VALUES
 (1, 'ADMINISTRADOR', 'Configura el sistema, administra el personal y supervisa la operación.'),
 (2, 'RECEPCIONISTA', 'Atiende a los clientes, mantiene sus datos y administra la agenda.'),
 (3, 'VETERINARIO',   'Atiende a las mascotas y registra la información clínica.');

-- Contraseña de todos los usuarios de prueba: VetCare2026 (hash BCrypt, costo 10)
INSERT INTO usuario (id_usuario, id_rol, nombre_usuario, contrasena_hash, nombre, apellidos, correo, activo) VALUES
 (1, 1, 'admin',     '$2a$10$f6FiKDN969l2hcJkTmK3defzSvtTXcbvIDuT.ztyqLD76ZyaHDnaK', 'Sofía',          'Rojas Méndez',   'admin@huellitas.example',     TRUE),
 (2, 2, 'recepcion', '$2a$10$f6FiKDN969l2hcJkTmK3defzSvtTXcbvIDuT.ztyqLD76ZyaHDnaK', 'Carmen',         'Vargas Solano',  'recepcion@huellitas.example', TRUE),
 (3, 3, 'mquesada',  '$2a$10$f6FiKDN969l2hcJkTmK3defzSvtTXcbvIDuT.ztyqLD76ZyaHDnaK', 'María Fernanda', 'Quesada Mora',   'mquesada@huellitas.example',  TRUE),
 (4, 3, 'larias',    '$2a$10$f6FiKDN969l2hcJkTmK3defzSvtTXcbvIDuT.ztyqLD76ZyaHDnaK', 'Luis Diego',     'Arias Campos',   'larias@huellitas.example',    TRUE),
 (5, 2, 'jperez',    '$2a$10$f6FiKDN969l2hcJkTmK3defzSvtTXcbvIDuT.ztyqLD76ZyaHDnaK', 'José',           'Pérez Ulate',    'jperez@huellitas.example',    FALSE);

INSERT INTO veterinario (id_veterinario, id_usuario, codigo_colegiado, especialidad) VALUES
 (1, 3, 'MV-1024', 'Medicina general'),
 (2, 4, 'MV-1187', 'Medicina felina y exóticos');

INSERT INTO propietario (id_propietario, identificacion, nombre, apellidos, telefono, correo, direccion) VALUES
 (1, '112340567',   'Andrea',    'Solano Brenes',    '88112233', 'andrea.solano@correo.example',  'San Isidro de El General, Barrio Los Ángeles, 100 m sur de la iglesia'),
 (2, '304560789',   'Esteban',   'Quirós Sánchez',   '87224455', 'esteban.quiros@correo.example', 'Daniel Flores, Residencial Las Palmas, casa 14'),
 (3, '205670891',   'Valeria',   'Fernández Araya',  '86335566', 'valeria.fdz@correo.example',    'San Isidro de El General, frente al Liceo UNESCO'),
 (4, '118900234',   'Mauricio',  'Chaves Monge',     '85446677', 'mchaves@correo.example',        'Pejibaye, 200 m este de la plaza'),
 (5, '701230456',   'Gabriela',  'Mora Jiménez',     '84557788', 'gaby.mora@correo.example',      'Palmares, calle principal, casa esquinera verde'),
 (6, '155812345678','Thomas',    'Keller',           '83668899', 'tkeller@correo.example',        'San Isidro de El General, Condominio Vista Real 3B'),
 (7, '603450987',   'Rebeca',    'Alfaro Cordero',   '72779900', 'rebeca.alfaro@correo.example',  'Rivas, 50 m norte de la escuela'),
 (8, '109870654',   'Jorge',     'Navarro Castro',   '61880011', 'jnavarro@correo.example',       'General Viejo, contiguo a la pulpería La Esquina');

INSERT INTO especie (id_especie, nombre) VALUES (1, 'Perro'), (2, 'Gato'), (3, 'Conejo');

INSERT INTO raza (id_raza, id_especie, nombre) VALUES
 (1, 1, 'Zaguate (mestizo)'), (2, 1, 'Labrador Retriever'), (3, 1, 'Pastor Alemán'),
 (4, 1, 'Poodle'),            (5, 1, 'Chihuahua'),          (6, 1, 'Golden Retriever'),
 (7, 2, 'Doméstico de pelo corto'), (8, 2, 'Siamés'),       (9, 2, 'Persa'),
 (10, 3, 'Mini Lop'),         (11, 3, 'Mestizo');

INSERT INTO mascota (id_mascota, id_propietario, id_raza, nombre, sexo, fecha_nacimiento, peso_kg, color) VALUES
 (1,  1, 2,  'Max',      'M', '2019-03-14', 31.40, 'Dorado'),
 (2,  1, 7,  'Luna',     'H', '2021-07-02',  4.10, 'Gris atigrado'),
 (3,  2, 5,  'Bombón',   'H', '2022-01-20',  2.30, 'Café claro'),
 (4,  3, 1,  'Rocky',    'M', NULL,         18.70, 'Negro con blanco'),
 (5,  4, 3,  'Toby',     'M', '2018-11-05', 36.20, 'Negro y fuego'),
 (6,  4, 8,  'Mishi',    'H', '2020-05-18',  3.60, 'Crema'),
 (7,  5, 4,  'Copito',   'M', '2017-09-09',  6.80, 'Blanco'),
 (8,  6, 6,  'Nala',     'H', '2023-02-11', 24.90, 'Dorado claro'),
 (9,  6, 10, 'Tambor',   'M', '2024-04-01',  1.70, 'Gris'),
 (10, 7, 9,  'Princesa', 'H', '2016-12-24',  4.80, 'Blanco'),
 (11, 8, 1,  'Canelo',   'M', '2020-08-30', 14.20, 'Canela'),
 (12, 8, 7,  'Pelusa',   'H', '2022-10-15',  3.90, 'Negro');

INSERT INTO servicio (id_servicio, nombre, descripcion, duracion_minutos, precio_referencia, activo) VALUES
 (1, 'Consulta general',         'Revisión clínica completa, diagnóstico y plan de tratamiento.',      30, 15000.00, TRUE),
 (2, 'Vacunación',               'Aplicación de vacunas según el esquema de la especie.',              30, 12000.00, TRUE),
 (3, 'Desparasitación',          'Desparasitación interna y externa con control de peso.',             30,  8000.00, TRUE),
 (4, 'Control de peso',          'Seguimiento nutricional y ajuste de la dieta.',                      30,  7000.00, TRUE),
 (5, 'Limpieza dental',          'Profilaxis dental con revisión de encías.',                          90, 45000.00, TRUE),
 (6, 'Control postoperatorio',   'Revisión de herida quirúrgica y retiro de puntos.',                  30, 10000.00, TRUE),
 (7, 'Baño medicado',            'Baño con champú dermatológico indicado por el veterinario.',         60, 14000.00, FALSE);

-- ---------------------------------------------------------------------
-- Citas con fechas relativas a hoy. Si el día calculado cae en domingo
-- (la clínica no atiende, RN-02), se corre al día hábil más cercano.
-- ---------------------------------------------------------------------
CREATE TEMPORARY TABLE tmp_cita (
    id_cita INT, id_mascota INT, id_veterinario INT, id_servicio SMALLINT, desfase INT,
    hora TIME, estado VARCHAR(12), motivo VARCHAR(200), reprogramaciones TINYINT, motivo_cancelacion VARCHAR(200)
);
INSERT INTO tmp_cita VALUES
 -- Pasadas (estados finales)
 (1,  1, 1, 2, -12, '08:00', 'ATENDIDA',    'Refuerzo anual de vacunas',                0, NULL),
 (2,  2, 2, 1, -10, '09:30', 'ATENDIDA',    'Vómitos ocasionales desde hace tres días', 0, NULL),
 (3,  5, 1, 6,  -8, '10:00', 'ATENDIDA',    'Retiro de puntos de cirugía en pata',      1, NULL),
 (4,  7, 2, 5,  -6, '13:00', 'ATENDIDA',    'Sarro y mal aliento',                      0, NULL),
 (5,  4, 1, 1,  -5, '15:00', 'NO_ASISTIO',  'Cojera en pata trasera izquierda',         0, NULL),
 (6, 10, 2, 4,  -4, '11:00', 'CANCELADA',   'Control de peso mensual',                  0, 'La propietaria viajó fuera del país esa semana.'),
 (7,  8, 1, 3,  -3, '08:30', 'ATENDIDA',    'Desparasitación trimestral',               0, NULL),
 (8, 11, 2, 1,  -2, '14:30', 'NO_ASISTIO',  'Picazón constante en las orejas',          0, NULL),
 (9,  3, 1, 2,  -1, '16:00', 'ATENDIDA',    'Primera dosis de vacuna antirrábica',      0, NULL),
 -- Hoy
 (10, 6, 2, 1,   0, '08:00', 'ATENDIDA',    'Estornudos y secreción nasal',             0, NULL),
 (11, 9, 2, 1,   0, '09:00', 'EN_ATENCION', 'Revisión general del conejo',              0, NULL),
 (12, 1, 1, 4,   0, '10:30', 'CONFIRMADA',  'Control de peso por sobrepeso',            0, NULL),
 (13,12, 1, 3,   0, '14:00', 'PROGRAMADA',  'Desparasitación de rutina',                0, NULL),
 (14, 5, 2, 2,   0, '15:30', 'CONFIRMADA',  'Vacuna polivalente anual',                 0, NULL),
 -- Próximas
 (15, 2, 2, 4,   1, '08:30', 'CONFIRMADA',  'Seguimiento de dieta gastrointestinal',    0, NULL),
 (16, 4, 1, 1,   1, '11:00', 'PROGRAMADA',  'Reprogramada: cojera en pata trasera',     1, NULL),
 (17, 7, 1, 5,   2, '13:00', 'PROGRAMADA',  'Segunda sesión de limpieza dental',        0, NULL),
 (18,10, 2, 4,   3, '10:00', 'PROGRAMADA',  'Control de peso mensual',                  0, NULL),
 (19,11, 1, 1,   4, '09:00', 'CONFIRMADA',  'Revisión de otitis',                       0, NULL),
 (20, 8, 2, 2,   5, '16:00', 'PROGRAMADA',  'Vacuna contra la leptospirosis',           0, NULL);

INSERT INTO cita (id_cita, id_mascota, id_veterinario, id_servicio, id_usuario_registro, fecha_hora_inicio,
                  fecha_hora_fin, motivo, estado, reprogramaciones, motivo_cancelacion, fecha_registro)
SELECT t.id_cita, t.id_mascota, t.id_veterinario, t.id_servicio, 2,
       TIMESTAMP(d.dia, t.hora),
       TIMESTAMP(d.dia, t.hora) + INTERVAL s.duracion_minutos MINUTE,
       t.motivo, t.estado, t.reprogramaciones, t.motivo_cancelacion,
       LEAST(TIMESTAMP(d.dia, t.hora) - INTERVAL 5 DAY, NOW() - INTERVAL 1 HOUR)
FROM tmp_cita t
JOIN servicio s ON s.id_servicio = t.id_servicio
JOIN LATERAL (
    SELECT CASE WHEN DAYOFWEEK(CURDATE() + INTERVAL t.desfase DAY) <> 1 THEN CURDATE() + INTERVAL t.desfase DAY
                WHEN t.desfase < 0 THEN CURDATE() + INTERVAL (t.desfase - 1) DAY
                ELSE CURDATE() + INTERVAL (t.desfase + 1) DAY END AS dia
) d;

-- Bitácora coherente con la Tabla 8: creación de cada cita...
INSERT INTO historial_estado_cita (id_cita, id_usuario, estado_anterior, estado_nuevo, fecha_hora, comentario)
SELECT id_cita, 2, NULL, 'PROGRAMADA', fecha_registro, 'Cita agendada' FROM cita;

-- ...confirmación (todas las que avanzaron más allá de PROGRAMADA, salvo las canceladas o sin asistencia)
INSERT INTO historial_estado_cita (id_cita, id_usuario, estado_anterior, estado_nuevo, fecha_hora, comentario)
SELECT id_cita, 2, 'PROGRAMADA', 'CONFIRMADA', fecha_registro + INTERVAL 1 HOUR, 'El propietario confirmó la asistencia por teléfono'
FROM cita WHERE estado IN ('CONFIRMADA', 'EN_ATENCION', 'ATENDIDA');

-- ...inicio de la atención por el veterinario asignado
INSERT INTO historial_estado_cita (id_cita, id_usuario, estado_anterior, estado_nuevo, fecha_hora, comentario)
SELECT c.id_cita, v.id_usuario, 'CONFIRMADA', 'EN_ATENCION', c.fecha_hora_inicio, 'Inicio de la consulta'
FROM cita c JOIN veterinario v ON v.id_veterinario = c.id_veterinario
WHERE c.estado IN ('EN_ATENCION', 'ATENDIDA');

-- ...registro de la atención
INSERT INTO historial_estado_cita (id_cita, id_usuario, estado_anterior, estado_nuevo, fecha_hora, comentario)
SELECT c.id_cita, v.id_usuario, 'EN_ATENCION', 'ATENDIDA', c.fecha_hora_fin, 'Atención registrada'
FROM cita c JOIN veterinario v ON v.id_veterinario = c.id_veterinario
WHERE c.estado = 'ATENDIDA';

-- ...cancelación e inasistencias
INSERT INTO historial_estado_cita (id_cita, id_usuario, estado_anterior, estado_nuevo, fecha_hora, comentario)
SELECT id_cita, 2, 'PROGRAMADA', 'CANCELADA', fecha_hora_inicio - INTERVAL 1 DAY, motivo_cancelacion
FROM cita WHERE estado = 'CANCELADA';

INSERT INTO historial_estado_cita (id_cita, id_usuario, estado_anterior, estado_nuevo, fecha_hora, comentario)
SELECT id_cita, 2, 'PROGRAMADA', 'NO_ASISTIO', fecha_hora_fin + INTERVAL 30 MINUTE, 'El cliente no se presentó ni avisó'
FROM cita WHERE estado = 'NO_ASISTIO';

-- Atenciones de las citas ATENDIDAS
INSERT INTO atencion (id_cita, diagnostico, tratamiento, peso_kg, temperatura_c, observaciones, fecha_proximo_control, fecha_registro)
SELECT c.id_cita, a.diagnostico, a.tratamiento, a.peso_kg, a.temperatura_c, a.observaciones,
       CASE WHEN a.dias_control IS NULL THEN NULL ELSE DATE(c.fecha_hora_inicio) + INTERVAL a.dias_control DAY END,
       c.fecha_hora_fin
FROM cita c
JOIN (
    SELECT 1 AS id_cita, 'Paciente sano. Se aplica refuerzo anual.' AS diagnostico, 'Vacuna polivalente (DHPPi + L).' AS tratamiento, 31.40 AS peso_kg, 38.6 AS temperatura_c, 'Ligero sobrepeso; se recomienda control.' AS observaciones, 365 AS dias_control
    UNION ALL SELECT 2, 'Gastritis leve por cambio de alimento.', 'Dieta gastrointestinal por 10 días y omeprazol 1 mg/kg cada 24 h.', 4.10, 38.9, NULL, 15
    UNION ALL SELECT 3, 'Herida cicatrizada correctamente.', 'Retiro de puntos. Limpieza con clorhexidina por 3 días.', 36.20, 38.4, NULL, NULL
    UNION ALL SELECT 4, 'Enfermedad periodontal grado 2.', 'Limpieza dental parcial; se programa segunda sesión.', 6.80, 38.7, 'Requiere segunda sesión por la edad del paciente.', 20
    UNION ALL SELECT 7, 'Paciente sano.', 'Desparasitante oral según peso.', 24.90, 38.5, NULL, 90
    UNION ALL SELECT 9, 'Paciente sano, apto para vacunación.', 'Vacuna antirrábica, primera dosis.', 2.30, 38.8, NULL, 365
    UNION ALL SELECT 10, 'Rinotraqueítis felina leve.', 'Nebulizaciones con suero fisiológico y lisina oral por 7 días.', 3.60, 39.4, 'Mantener a la gata en un lugar sin corrientes de aire.', 7
) a ON a.id_cita = c.id_cita
WHERE c.estado = 'ATENDIDA';

DROP TEMPORARY TABLE tmp_cita;

-- Comprobación rápida
SELECT 'rol' AS tabla, COUNT(*) AS registros FROM rol
UNION ALL SELECT 'usuario', COUNT(*) FROM usuario
UNION ALL SELECT 'veterinario', COUNT(*) FROM veterinario
UNION ALL SELECT 'propietario', COUNT(*) FROM propietario
UNION ALL SELECT 'especie', COUNT(*) FROM especie
UNION ALL SELECT 'raza', COUNT(*) FROM raza
UNION ALL SELECT 'mascota', COUNT(*) FROM mascota
UNION ALL SELECT 'servicio', COUNT(*) FROM servicio
UNION ALL SELECT 'cita', COUNT(*) FROM cita
UNION ALL SELECT 'historial_estado_cita', COUNT(*) FROM historial_estado_cita
UNION ALL SELECT 'atencion', COUNT(*) FROM atencion;
