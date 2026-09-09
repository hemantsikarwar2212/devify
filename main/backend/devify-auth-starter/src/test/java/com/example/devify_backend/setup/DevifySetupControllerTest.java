package com.example.devify_backend.setup;

import com.example.devify_backend.config.AppProperties;
import com.example.devify_backend.setup.controller.DevifySetupController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DevifySetupControllerTest {

    private final AppProperties appProperties = new AppProperties();
    private final DevifySetupController controller = new DevifySetupController(appProperties, null);

    @Test
    @DisplayName("getStatus: Should return status payload with app and mail info")
    void getStatus_ShouldReturnValidPayload() {
        appProperties.setName("DevifyTestApp");

        ResponseEntity<Map<String, Object>> response = controller.getStatus();

        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals("DevifyTestApp", body.get("appName"));
        assertTrue(body.containsKey("database"));
        assertTrue(body.containsKey("mail"));
        assertTrue(body.containsKey("oauth"));
    }

    @Test
    @DisplayName("generateKey: Should generate valid Base64 256-bit key")
    void generateKey_ShouldReturnValidKey() {
        ResponseEntity<Map<String, String>> response = controller.generateKey();

        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        String key = response.getBody().get("key");
        assertNotNull(key);
        assertTrue(key.length() >= 32);
    }
}
