package app.usuarios_service;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class JwtService {

    private final JwtEncoder encoder;

    public JwtService(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    public String generarToken(Usuario usuario) {

        Instant ahora = Instant.now();

        String autoridad = usuario.isCambiarPassword()
                ? "PENDIENTE_PASSWORD"
                : usuario.getRol().name();

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer("carabinero-usuarios")

                .issuedAt(ahora)

                .expiresAt(
                        ahora.plus(1, ChronoUnit.HOURS)
                )

                .subject(
                        usuario.getId().toString()
                )

                .claim(
                        "correo",
                        usuario.getCorreo()
                )

                .claim(
                        "rol",
                        usuario.getRol().name()
                )

                .claim(
                        "cambiarPassword",
                        usuario.isCambiarPassword()
                )

                .claim(
                        "versionSesion",
                        Long.toString(usuario.getVersionSesion())
                )

                .claim(
                        "roles",
                        List.of(autoridad)
                )

                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return encoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }
}