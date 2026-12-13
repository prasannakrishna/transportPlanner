package com.bhagwat.scm.transportPlanner.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import java.util.List;
/**
 * The carrier portal calls this service from the browser (Transport Plans, Transport Orders, Consignments), so it must answer the browser's preflight.
 * Without this every one of those screens failed with "Failed to fetch". Only the listed origins are allowed (commart.cors.allowed-origins, comma separated; default: the local
 * portal ports), and no cookies are involved: the portal sends a bearer token.
 */
@Configuration
public class CorsConfig {
    @Bean
    public CorsFilter corsFilter(@Value("${commart.cors.allowed-origins:http://localhost:5173,http://localhost:5174,http://localhost:5175,http://localhost:3000}") List<String> origins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(false);
        config.setMaxAge(600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
