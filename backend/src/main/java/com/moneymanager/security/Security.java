package com.moneymanager.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.net.URI;
import java.util.Base64;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;

@Configuration
public class Security {
    @Bean
    SecretKeySpec jwtKey(@Value("${app.jwt-secret:}") String secret, Environment environment) {
        byte[] bytes;
        if (secret.isBlank() && !environment.acceptsProfiles(Profiles.of("prod"))) {
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        } else {
            bytes = Base64.getDecoder().decode(secret);
            if (bytes.length < 32) throw new IllegalArgumentException("JWT_SECRET needs at least 32 decoded bytes");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKeySpec key, @Value("${app.backend-url}") String backend, Environment environment) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).build();
        validateOrigin(backend, environment);
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(backend));
        return decoder;
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKeySpec key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/auth/register", "/auth/login", "/auth/activate").permitAll()
                .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
            .build();
    }

    private void validateOrigin(String value, Environment environment) {
        URI uri = URI.create(value);
        boolean production = environment.acceptsProfiles(Profiles.of("prod"));
        if (uri.getHost() == null || !uri.getPath().isEmpty() || uri.getQuery() != null || uri.getFragment() != null ||
                uri.getUserInfo() != null || !("https".equals(uri.getScheme()) || (!production && "http".equals(uri.getScheme())))) {
            throw new IllegalArgumentException("FRONTEND_URL and BACKEND_URL must be origins without paths or trailing slashes. Production requires HTTPS.");
        }
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.frontend-url}") String frontend, Environment environment) {
        validateOrigin(frontend, environment);
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(frontend));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Content-Disposition"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
