package com.vetcare.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Autenticación por formulario, cifrado BCrypt y autorización por rol (RF-01, RF-02, RNF-01, RNF-05).
 * Las reglas se aplican en el servidor: aunque alguien escriba una URL protegida a mano,
 * recibe la página «Acceso denegado» (403). La protección CSRF está activa por defecto.
 * Permisos según la Tabla 11 del documento del proyecto.
 */
@Configuration
public class SecurityConfig {

    private static final String ADMIN = "ADMINISTRADOR";
    private static final String RECEP = "RECEPCIONISTA";
    private static final String VET = "VETERINARIO";

    @Bean
    public SecurityFilterChain filtroSeguridad(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/img/**", "/error", "/acceso-denegado").permitAll()
                // Administración: usuarios, especies y estado de la base de datos
                .requestMatchers("/usuarios/**", "/sistema/**", "/especies/**").hasRole(ADMIN)
                // Servicios y especies: el administrador gestiona; los demás consultan
                .requestMatchers(HttpMethod.GET, "/servicios").hasAnyRole(ADMIN, RECEP, VET)
                .requestMatchers("/servicios/**").hasRole(ADMIN)
                // Propietarios y mascotas: veterinario solo consulta. Las rutas de formularios
                // van antes porque "/propietarios/{id}" también coincidiría con "/propietarios/nuevo".
                .requestMatchers("/propietarios/nuevo", "/propietarios/*/editar", "/mascotas/nueva", "/mascotas/*/editar")
                    .hasAnyRole(ADMIN, RECEP)
                .requestMatchers(HttpMethod.GET, "/propietarios", "/propietarios/{id}", "/mascotas", "/mascotas/{id}")
                    .hasAnyRole(ADMIN, RECEP, VET)
                .requestMatchers("/propietarios/**", "/mascotas/**").hasAnyRole(ADMIN, RECEP)
                // Agenda (Tabla 8): agendar y cambiar estados es de administración y recepción;
                // iniciar y registrar la atención, solo del veterinario (RN-08)
                .requestMatchers("/citas/nueva", "/citas/*/confirmar", "/citas/*/reprogramar",
                                 "/citas/*/cancelar", "/citas/*/no-asistio").hasAnyRole(ADMIN, RECEP)
                .requestMatchers("/citas/*/iniciar", "/citas/*/atencion").hasRole(VET)
                .requestMatchers(HttpMethod.GET, "/citas", "/citas/{id}").hasAnyRole(ADMIN, RECEP, VET)
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("usuario")
                .passwordParameter("contrasena")
                .defaultSuccessUrl("/panel", true)
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?salida")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll())
            .exceptionHandling(ex -> ex.accessDeniedPage("/acceso-denegado"));
        return http.build();
    }

    /** BCrypt: las contraseñas se guardan con hash y sal, nunca en texto plano. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
