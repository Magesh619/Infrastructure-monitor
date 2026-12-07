package com.example.monitor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {

    @Test
    void healthEndpointReturnsUpStatus() {
        assertEquals(
                "{\"status\":\"UP\",\"service\":\"Infrastructure Health Monitor\"}",
                App.healthResponse()
        );
    }

    @Test
    void statusEndpointReturnsRunningStatus() {
        String response = App.statusResponse();
        assertTrue(response.contains("\"status\":\"RUNNING\""));
        assertTrue(response.contains("\"version\":\"1.0.0\""));
    }
}
