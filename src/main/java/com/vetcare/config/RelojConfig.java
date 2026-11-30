package com.vetcare.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Reloj del sistema como bean: las reglas que dependen de «ahora» (RN-01, RN-09)
 * pueden probarse con un reloj fijo en las pruebas automatizadas.
 */
@Configuration
public class RelojConfig {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
