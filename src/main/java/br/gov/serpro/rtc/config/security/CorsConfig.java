package br.gov.serpro.rtc.config.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * CORS para permitir que a interface do NexContábil consuma a API RTC.
 * Não habilita credenciais; a API é stateless e as rotas são públicas.
 */
@Configuration
public class CorsConfig {

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(
            "https://nexcontabil-online.vercel.app",
            "https://nexcontabil-online-git-f-45e486-allanjordaocontabilidade-glitch.vercel.app",
            "https://nexcontabil-online-git-f-eadd9a-allanjordaocontabilidade-glitch.vercel.app",
            "https://nexcontabil-online-2sqgqp8y0-allanjordaocontabilidade-glitch.vercel.app",
            "https://nexcontabil-online-git-r-ccdc29-allanjordaocontabilidade-glitch.vercel.app",
            "http://localhost:3000",
            "http://127.0.0.1:3000"
        ));
        config.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        config.setAllowedHeaders(List.of("Accept", "Content-Type"));
        config.setExposedHeaders(List.of("x-warning-dados-simulados", "Cache-Control"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
