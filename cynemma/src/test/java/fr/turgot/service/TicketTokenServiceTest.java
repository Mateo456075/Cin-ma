package fr.turgot.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import org.junit.Test;

public class TicketTokenServiceTest {
    private static final String TEST_SECRET = "unit-test-secret-with-at-least-32-bytes";

    @Test
    public void signsAndVerifiesTicketUuid() {
        TicketTokenService service = new TicketTokenService(TEST_SECRET);
        TicketTokenService.GeneratedTicket generated = service.generate();

        assertTrue(generated.token().startsWith("CINEMA1.k1."));
        assertEquals(generated.publicUuid(),
                service.verifyAndGetPublicUuid(generated.token()).orElseThrow());
    }

    @Test
    public void rejectsChangedUuidAndSignature() {
        TicketTokenService service = new TicketTokenService(TEST_SECRET);
        String token = service.generate().token();
        String[] parts = token.split("\\.");

        parts[2] = UUID.randomUUID().toString();
        assertFalse(service.verifyAndGetPublicUuid(String.join(".", parts)).isPresent());

        parts = token.split("\\.");
        char replacement = parts[3].charAt(0) == 'A' ? 'B' : 'A';
        parts[3] = replacement + parts[3].substring(1);
        assertFalse(service.verifyAndGetPublicUuid(String.join(".", parts)).isPresent());
    }

    @Test
    public void auditExcerptDoesNotContainSignature() {
        TicketTokenService.GeneratedTicket generated = new TicketTokenService(TEST_SECRET).generate();

        String excerpt = TicketTokenService.auditExcerpt(generated.token());

        assertEquals("CINEMA1.k1." + generated.publicUuid().toString().substring(0, 8) + "...",
                excerpt);
        assertFalse(excerpt.contains(generated.token().substring(
                generated.token().lastIndexOf('.') + 1)));
    }

    @Test
    public void rejectsMalformedToken() {
        assertFalse(new TicketTokenService(TEST_SECRET)
                .verifyAndGetPublicUuid("CINEMA1.k1.not-a-uuid.invalid").isPresent());
        assertEquals("INVALID_TOKEN", TicketTokenService.auditExcerpt("not a token"));
    }
}
