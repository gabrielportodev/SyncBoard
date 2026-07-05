package me.gabrielporto.syncboard.backend.auth.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.config.JwtProperties;
import me.gabrielporto.syncboard.backend.shared.exception.UnauthorizedException;
import me.gabrielporto.syncboard.backend.user.domain.User;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final ObjectMapper objectMapper;
    private final JwtProperties jwtProperties;

    public String generateToken(User user) {
        var now = Instant.now();
        var expiration = now.plus(jwtProperties.getExpirationMinutes(), ChronoUnit.MINUTES);

        var header = new LinkedHashMap<String, Object>();
        header.put("alg", "HS256");
        header.put("typ", "JWT");

        var payload = new LinkedHashMap<String, Object>();
        payload.put("sub", user.getId().toString());
        payload.put("email", user.getEmail());
        payload.put("iat", now.getEpochSecond());
        payload.put("exp", expiration.getEpochSecond());

        var encodedHeader = encodeJson(header);
        var encodedPayload = encodeJson(payload);
        var content = encodedHeader + "." + encodedPayload;
        var signature = sign(content);

        return content + "." + signature;
    }

    public String extractEmail(String token) {
        return readPayload(token).get("email").toString();
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(readPayload(token).get("sub").toString());
    }

    public void validateToken(String token) {
        var parts = splitToken(token);
        var expectedSignature = sign(parts[0] + "." + parts[1]);

        if (!constantTimeEquals(expectedSignature, parts[2])) {
            throw new UnauthorizedException("Token de autenticação inválido.");
        }

        var payload = readPayload(token);
        var expiration = ((Number) payload.get("exp")).longValue();

        if (Instant.now().getEpochSecond() >= expiration) {
            throw new UnauthorizedException("Token de autenticação expirado.");
        }
    }

    private Map<String, Object> readPayload(String token) {
        try {
            var parts = splitToken(token);
            var payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            return objectMapper.readValue(payloadBytes, new TypeReference<>() {
            });
        } catch (UnauthorizedException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new UnauthorizedException("Token de autenticação inválido.");
        }
    }

    private String[] splitToken(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("Token de autenticação inválido.");
        }

        var parts = token.split("\\.");
        if (parts.length != 3) {
            throw new UnauthorizedException("Token de autenticação inválido.");
        }

        return parts;
    }

    private String encodeJson(Map<String, Object> value) {
        try {
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(value));
        } catch (Exception exception) {
            throw new IllegalStateException("Não foi possível gerar o token de autenticação.", exception);
        }
    }

    private String sign(String content) {
        try {
            var mac = Mac.getInstance(HMAC_ALGORITHM);
            var key = new SecretKeySpec(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
            mac.init(key);
            var signature = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));

            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception exception) {
            throw new IllegalStateException("Não foi possível assinar o token de autenticação.", exception);
        }
    }

    private boolean constantTimeEquals(String first, String second) {
        return java.security.MessageDigest.isEqual(
                first.getBytes(StandardCharsets.UTF_8),
                second.getBytes(StandardCharsets.UTF_8)
        );
    }
}
