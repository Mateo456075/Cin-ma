package fr.turgot.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class TicketTokenService {
    private static final String TOKEN_PREFIX = "CINEMA1";
    private static final String KEY_ID = "k1";
    private static final String SECRET_PROPERTY = "cynemma.ticket.hmac.secret";
    private static final String SECRET_ENVIRONMENT_VARIABLE = "CYNEMMA_TICKET_HMAC_SECRET";
    private static final Pattern KEY_ID_PATTERN = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final int SHA256_SIGNATURE_LENGTH = 32;
    private static final int MINIMUM_SECRET_BYTES = 32;

    private final String configuredSecret;

    public TicketTokenService() {
        configuredSecret = null;
    }

    public TicketTokenService(String secret) {
        validateSecret(secret);
        configuredSecret = secret;
    }

    public GeneratedTicket generate() {
        UUID publicUuid = UUID.randomUUID();
        return new GeneratedTicket(publicUuid, generateToken(publicUuid));
    }

    public String generateToken(UUID publicUuid) {
        String payload = TOKEN_PREFIX + "." + KEY_ID + "." + publicUuid;
        byte[] signature = sign(payload);
        String encodedSignature = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        return payload + "." + encodedSignature;
    }

    public Optional<UUID> verifyAndGetPublicUuid(String token) {
        ParsedToken parsed = parse(token);
        if (parsed == null || !KEY_ID.equals(parsed.keyId())) {
            return Optional.empty();
        }

        byte[] expectedSignature = sign(parsed.payload());
        if (!MessageDigest.isEqual(expectedSignature, parsed.signature())) {
            return Optional.empty();
        }
        return Optional.of(parsed.publicUuid());
    }

    public static String auditExcerpt(String token) {
        ParsedToken parsed = parse(token);
        if (parsed == null) {
            return "INVALID_TOKEN";
        }
        return TOKEN_PREFIX + "." + parsed.keyId() + "."
                + parsed.publicUuid().toString().substring(0, 8) + "...";
    }

    private byte[] sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Impossible d'initialiser HMAC-SHA256.", e);
        }
    }

    private String secret() {
        String secret = configuredSecret;
        if (secret == null || secret.isBlank()) {
            secret = System.getProperty(SECRET_PROPERTY);
        }
        if (secret == null || secret.isBlank()) {
            secret = System.getenv(SECRET_ENVIRONMENT_VARIABLE);
        }
        validateSecret(secret);
        return secret;
    }

    private static void validateSecret(String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MINIMUM_SECRET_BYTES) {
            throw new IllegalStateException(
                    "Configurez -D" + SECRET_PROPERTY + " ou " + SECRET_ENVIRONMENT_VARIABLE
                            + " avec au moins 32 octets.");
        }
    }

    private static ParsedToken parse(String token) {
        if (token == null || token.length() > 256) {
            return null;
        }

        String[] parts = token.split("\\.", -1);
        if (parts.length != 4 || !TOKEN_PREFIX.equals(parts[0])
                || !KEY_ID_PATTERN.matcher(parts[1]).matches()) {
            return null;
        }

        try {
            UUID publicUuid = UUID.fromString(parts[2]);
            if (!publicUuid.toString().equals(parts[2])) {
                return null;
            }
            byte[] signature = Base64.getUrlDecoder().decode(parts[3]);
            if (signature.length != SHA256_SIGNATURE_LENGTH
                    || !Base64.getUrlEncoder().withoutPadding().encodeToString(signature).equals(parts[3])) {
                return null;
            }
            return new ParsedToken(parts[1], parts[0] + "." + parts[1] + "." + parts[2],
                    publicUuid, signature);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public record GeneratedTicket(UUID publicUuid, String token) {
    }

    private record ParsedToken(String keyId, String payload, UUID publicUuid, byte[] signature) {
    }
}
