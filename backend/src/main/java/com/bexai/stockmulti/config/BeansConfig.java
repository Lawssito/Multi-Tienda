package com.bexai.stockmulti.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Objetos (beans) que Spring crea una vez y entrega a quien los necesite. */
@Configuration
public class BeansConfig {

    // BCrypt convierte la contraseña en un hash irreversible (con "sal" aleatoria).
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
