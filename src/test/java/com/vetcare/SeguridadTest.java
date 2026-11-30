package com.vetcare;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** Arranque del contexto completo (con H2) y reglas de acceso por rol (RF-01, RF-02, RNF-01, RNF-05). */
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadTest {

    @Autowired
    MockMvc mvc;

    @Test
    @DisplayName("La pantalla de inicio de sesión es pública")
    void loginEsPublico() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Sin sesión, una página interna redirige al inicio de sesión")
    void sinSesionRedirigeAlLogin() throws Exception {
        mvc.perform(get("/propietarios")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("Credenciales inválidas vuelven al login con error")
    void credencialesInvalidas() throws Exception {
        mvc.perform(post("/login").param("usuario", "nadie").param("contrasena", "mala1234").with(csrf()))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    @DisplayName("Un formulario sin token CSRF es rechazado")
    void sinCsrfSeRechaza() throws Exception {
        mvc.perform(post("/login").param("usuario", "admin").param("contrasena", "x"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    @DisplayName("Un POST sin token CSRF con sesión iniciada muestra la página 403")
    void postSinCsrfMuestra403() throws Exception {
        mvc.perform(post("/propietarios/guardar")).andExpect(status().isForbidden());
        // Spring reenvía la petición rechazada a /acceso-denegado conservando el método POST
        mvc.perform(post("/acceso-denegado").with(csrf())).andExpect(status().isForbidden())
                .andExpect(view().name("error/403"));
    }

    @Test
    @WithMockUser(roles = "VETERINARIO")
    @DisplayName("Un veterinario no puede entrar a la administración de usuarios (403)")
    void veterinarioNoAdministraUsuarios() throws Exception {
        mvc.perform(get("/usuarios")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "VETERINARIO")
    @DisplayName("Un veterinario no puede agendar citas ni registrar propietarios (403)")
    void veterinarioNoAgenda() throws Exception {
        mvc.perform(get("/citas/nueva")).andExpect(status().isForbidden());
        mvc.perform(get("/propietarios/nuevo")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    @DisplayName("Recepción no puede ver el estado de la base de datos (403)")
    void recepcionNoVeSistema() throws Exception {
        mvc.perform(get("/sistema/estado-bd")).andExpect(status().isForbidden());
    }
}
