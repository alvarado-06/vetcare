# VetCare

Sistema web de gestión de citas y expedientes clínicos para la **Clínica Veterinaria Huellitas** (caso simulado).
Proyecto final del curso ISB-32 Programación Avanzada, UISIL.

**Estado: Proyecto 3 · versión 1.0.0** — sistema completo: agenda con todo el ciclo de vida de la cita, expedientes clínicos y administración.

| Componente | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 3.5.6, Spring MVC, Spring Security |
| Vistas | Thymeleaf, HTML5 y CSS3 |
| Persistencia | Spring Data JPA (Hibernate) |
| Base de datos | MySQL 8.4 |
| Construcción | Maven (incluye Maven Wrapper) |
| Pruebas | JUnit 5, Spring Boot Test, H2 en memoria |

## Instalación

Requisitos: JDK 21 o superior y MySQL Server 8.x en `localhost:3306`.

1. **Crear la base de datos** (se borra y se crea desde cero, con datos de prueba ficticios). En PowerShell:

   ```powershell
   powershell -ExecutionPolicy Bypass -File database\instalar_bd.ps1
   ```

   El script pide la contraseña de `root`, ejecuta `database/vetcare.sql`, crea el usuario `vetcare_app` (SELECT, INSERT y UPDATE) con una contraseña aleatoria y la guarda en la variable de entorno de Windows `VETCARE_DB_PASSWORD`.

   Para hacerlo a mano: ejecute `database/vetcare.sql` en MySQL Workbench, edite y ejecute `database/crear_usuario_app.sql`, y defina `VETCARE_DB_PASSWORD` con la contraseña elegida.

2. **Ejecutar la aplicación.** Cierre y vuelva a abrir la terminal o IntelliJ IDEA para que tome la variable; luego:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   O abra la carpeta en IntelliJ IDEA y ejecute `VetCareApplication`. La aplicación queda en <http://localhost:8080>.

### Variables de entorno

| Variable | Obligatoria | Valor por defecto |
|---|---|---|
| `VETCARE_DB_PASSWORD` | Sí | — |
| `VETCARE_DB_USER` | No | `vetcare_app` |
| `VETCARE_DB_URL` | No | `jdbc:mysql://localhost:3306/vetcare?...` |
| `VETCARE_PORT` | No | `8080` |

Ninguna contraseña se guarda en el repositorio.

## Usuarios de prueba

Datos ficticios. La contraseña de todos es `VetCare2026`.

| Usuario | Rol |
|---|---|
| `admin` | Administrador |
| `recepcion` | Recepcionista |
| `mquesada`, `larias` | Veterinario |
| `jperez` | Recepcionista **inactivo** (no puede ingresar) |

## Pruebas

```powershell
.\mvnw.cmd test
```

Son 38 pruebas: reglas para agendar (RN-01 a RN-05), todas las transiciones de la cita (Tabla 8), reglas de usuarios (RN-15), permisos por rol y dos pruebas de integración del ciclo completo. Usan H2 en memoria, así que no necesitan MySQL.

## Estructura

```
database/            vetcare.sql · crear_usuario_app.sql · instalar_bd.ps1
docs/proyecto-1/     propuesta (Avance 1)
docs/proyecto-2/     diagramas/ (ER, arquitectura, navegación) · capturas/
src/main/java/com/vetcare/
  config/            seguridad y reloj
  controller/        controladores MVC (sin lógica de negocio)
  dto/               formularios con validaciones
  entity/            11 entidades JPA
  exception/         excepciones y manejador global de errores
  repository/        repositorios de Spring Data JPA
  security/          inicio de sesión con usuarios de la base de datos
  service/           reglas de negocio y transacciones
src/main/resources/  application.properties · templates/ · static/
src/test/java/       pruebas automatizadas
```

## Funcionalidades

| Módulo | Qué permite | Roles |
|---|---|---|
| Inicio de sesión | Ingresar y cerrar sesión; sesión de 30 minutos | Todos |
| Panel principal | Indicadores del día y del mes, servicios más solicitados | Todos (según el rol) |
| Agenda de citas | Agendar, confirmar, reprogramar (máx. 2), cancelar con motivo, registrar inasistencia, con bitácora de cada cambio | Administrador, Recepcionista |
| Atención | Iniciar la consulta y registrar diagnóstico, tratamiento, peso y temperatura | Veterinario asignado |
| Propietarios y mascotas | Registrar, consultar, editar, activar y desactivar; expediente con historial clínico | Administrador, Recepcionista (Veterinario consulta) |
| Servicios | Catálogo con duración y precio; registrar, editar y desactivar | Administrador (los demás consultan) |
| Especies y razas | Catálogo para registrar mascotas | Administrador |
| Usuarios | Crear, editar, activar y desactivar; perfil de veterinario | Administrador |
| Estado de la base de datos | Comprobar la conexión con MySQL | Administrador |

Los registros con historial no se borran: se desactivan (RN-11). Las atenciones y la bitácora tampoco se pueden borrar desde la base de datos (disparadores).