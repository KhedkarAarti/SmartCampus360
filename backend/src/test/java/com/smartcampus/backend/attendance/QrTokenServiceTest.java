package com.smartcampus.backend.attendance;

import com.smartcampus.backend.attendance.service.QrTokenService;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class QrTokenServiceTest {
    private final QrTokenService service = new QrTokenService();

    @Test
    void tokenIsHighEntropyHashedAndComparedWithoutStoringRawValue() {
        String token = service.createToken();
        String hash = service.hash(token);

        assertEquals(43, token.length());
        assertNotEquals(token, hash);
        assertTrue(service.matches(token, hash));
        assertFalse(service.matches(token + "x", hash));
        assertEquals(32, Base64.getDecoder().decode(hash).length);
    }

    @Test
    void qrPayloadProducesAValidPngDataUrl() {
        String image = service.createPngDataUrl("session-code|opaque-token");

        assertTrue(image.startsWith("data:image/png;base64,"));
        byte[] png = Base64.getDecoder().decode(image.substring(image.indexOf(',') + 1));
        assertEquals((byte) 0x89, png[0]);
        assertEquals((byte) 0x50, png[1]);
    }
}
