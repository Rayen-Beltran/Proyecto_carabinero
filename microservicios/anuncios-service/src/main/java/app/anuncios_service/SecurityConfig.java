package app.anuncios_service;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;
import java.util.Objects;
import java.util.Set;

@Configuration
public class SecurityConfig {

    // ==========================
    // CLAVE JWT
    // ==========================

    @Bean
    public SecretKey jwtKey(
            @Value("${app.jwt.secret}") String secret
    ) {

        byte[] bytes = Base64.getDecoder()
                .decode(secret);

        if (bytes.length < 32) {

            throw new IllegalArgumentException(
                    "La clave JWT debe tener al menos 32 bytes"
            );
        }

        return new SecretKeySpec(
                bytes,
                "HmacSHA256"
        );
    }

    // ==========================
    // VALIDAR TOKEN
    // ==========================

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey key,
            JdbcTemplate jdbc
    ) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> validarUsuario = jwt -> {

            try {

                Long id = Long.valueOf(
                        jwt.getSubject()
                );

                String correo = jwt.getClaimAsString(
                        "correo"
                );

                String rol = jwt.getClaimAsString(
                        "rol"
                );

                Long version = Long.valueOf(
                        jwt.getClaimAsString("versionSesion")
                );

                Boolean cambiarPassword =
                        jwt.getClaimAsBoolean(
                                "cambiarPassword"
                        );

                if (correo == null ||
                        rol == null ||
                        !Set.of(
                                "ALUMNO",
                                "PROFESOR",
                                "ADMINISTRADOR"
                        ).contains(rol)) {

                    return tokenInvalido();
                }

                Long cantidad = jdbc.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM public.usuarios
                        WHERE id = ?
                        AND correo = ?
                        AND rol = ?
                        AND activo = true
                        AND cambiar_password = ?
                        AND version_sesion = ?
                        """,
                        Long.class,
                        id,
                        correo,
                        rol,
                        cambiarPassword,
                        version
                );

                if (Objects.equals(cantidad, 1L)) {

                    return OAuth2TokenValidatorResult.success();
                }

            } catch (IllegalArgumentException e) {

                return tokenInvalido();
            }

            return tokenInvalido();
        };

        decoder.setJwtValidator(

                new DelegatingOAuth2TokenValidator<>(

                        JwtValidators.createDefaultWithIssuer(
                                "carabinero-usuarios"
                        ),

                        validarUsuario
                )
        );

        return decoder;
    }

    private OAuth2TokenValidatorResult tokenInvalido() {

        return OAuth2TokenValidatorResult.failure(

                new OAuth2Error(
                        "invalid_token"
                )
        );
    }

    // ==========================
    // IDENTIFICAR PERMISOS
    // ==========================

    @Bean
    public JwtAuthenticationConverter
    jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authorities =
                new JwtGrantedAuthoritiesConverter();

        authorities.setAuthoritiesClaimName("roles");

        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                authorities
        );

        return converter;
    }

    // ==========================
    // SEGURIDAD DE ENDPOINTS
    // ==========================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter converter
    ) throws Exception {

        http

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // TODOS LOS ROLES PUEDEN LEER

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/anuncios",
                                "/api/anuncios/**"
                        ).hasAnyRole(
                                "ALUMNO",
                                "PROFESOR",
                                "ADMINISTRADOR"
                        )

                        // CREAR ANUNCIOS

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/anuncios"
                        ).hasAnyRole(
                                "PROFESOR",
                                "ADMINISTRADOR"
                        )

                        // EDITAR ANUNCIOS

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/anuncios/**"
                        ).hasAnyRole(
                                "PROFESOR",
                                "ADMINISTRADOR"
                        )

                        // ELIMINAR ANUNCIOS

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/anuncios/**"
                        ).hasAnyRole(
                                "PROFESOR",
                                "ADMINISTRADOR"
                        )

                        // BLOQUEAR OTRAS SOLICITUDES

                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth -> oauth

                        .jwt(jwt -> jwt

                                .jwtAuthenticationConverter(
                                        converter
                                )
                        )
                );

        return http.build();
    }
}