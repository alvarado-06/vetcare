package com.vetcare.service;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Comprueba la conexión entre la aplicación y MySQL (evidencia técnica del Proyecto 2).
 * Muestra el motor, la versión, la base de datos y la cantidad de registros por tabla,
 * sin exponer contraseñas.
 */
@Service
public class EstadoBaseDatosService {

    static final List<String> TABLAS = List.of("rol", "usuario", "veterinario", "propietario", "especie", "raza",
            "mascota", "servicio", "cita", "historial_estado_cita", "atencion");

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;

    public EstadoBaseDatosService(DataSource dataSource, JdbcTemplate jdbc) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
    }

    public Map<String, String> conexion() throws Exception {
        Map<String, String> datos = new LinkedHashMap<>();
        try (Connection c = dataSource.getConnection()) {
            DatabaseMetaData md = c.getMetaData();
            datos.put("Motor", md.getDatabaseProductName() + " " + md.getDatabaseProductVersion());
            datos.put("Controlador JDBC", md.getDriverName() + " " + md.getDriverVersion());
            String url = md.getURL();
            datos.put("URL de conexión", url.contains("?") ? url.substring(0, url.indexOf('?')) : url);
            datos.put("Usuario de la base de datos", md.getUserName());
            datos.put("Base de datos en uso", c.getCatalog());
        }
        datos.put("Hora del servidor de base de datos", String.valueOf(jdbc.queryForObject("SELECT NOW()", Object.class)));
        return datos;
    }

    /** Cantidad de registros por tabla. Los nombres vienen de una lista fija, no de la petición. */
    public Map<String, Long> registrosPorTabla() {
        Map<String, Long> conteos = new LinkedHashMap<>();
        for (String tabla : TABLAS) {
            conteos.put(tabla, jdbc.queryForObject("SELECT COUNT(*) FROM " + tabla, Long.class));
        }
        return conteos;
    }
}
