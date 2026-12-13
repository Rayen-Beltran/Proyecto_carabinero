package app.usuarios_service;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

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

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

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

    @Bean
    public JwtEncoder jwtEncoder(SecretKey key) {

        return NimbusJwtEncoder
                .withSecretKey(key)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey key,
            UsuarioRepository repository
    ) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> validarUsuario = jwt -> {

            try {

                Long id = Long.valueOf(jwt.getSubject());

                boolean valido = repository.findById(id)

                        .filter(Usuario::isActivo)

                        .filter(u -> u.getRol().name().equals(
                                jwt.getClaimAsString("rol")
                        ))

                        .filter(u -> u.getCorreo().equals(
                                jwt.getClaimAsString("correo")
                        ))

                        .filter(u -> Objects.equals(
                                u.isCambiarPassword(),
                                jwt.getClaimAsBoolean("cambiarPassword")
                        ))

                        .filter(u -> Objects.equals(
                                Long.toString(u.getVersionSesion()),
                                jwt.getClaimAsString("versionSesion")
                        ))

                        .isPresent();

                if (valido) {

                    return OAuth2TokenValidatorResult.success();
                }

            } catch (IllegalArgumentException e) {
                // Token inválido
            }

            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token")
            );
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

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/me"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/auth/me"
                        ).hasAnyRole(
                                "ALUMNO",
                                "PROFESOR",
                                "ADMINISTRADOR"
                        )

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/cambiar-password"
                        ).hasAnyRole(
                                "PENDIENTE_PASSWORD",
                                "ALUMNO",
                                "PROFESOR",
                                "ADMINISTRADOR"
                        )

                        .requestMatchers(
                                "/api/admin/**"
                        ).hasRole("ADMINISTRADOR")

                        .requestMatchers(
                                "/api/cuestionarios",
                                "/api/cuestionarios/**"
                        ).hasAnyRole(
                                "ALUMNO",
                                "PROFESOR",
                                "ADMINISTRADOR"
                        )

                        .requestMatchers(
                                "/api/materias",
                                "/api/materias/**"
                        ).hasAnyRole(
                                "ALUMNO",
                                "PROFESOR",
                                "ADMINISTRADOR"
                        )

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