package com.meddibuddy.upload;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class NeonObjectStorageConfigurationTest {
    @Test
    void buildsS3ClientWithTheConfiguredEndpointAndRegion() {
        assertDoesNotThrow(() -> {
            try (var client = new NeonObjectStorageConfiguration().neonS3Client(
                    "https://storage.example.test",
                    "us-east-1",
                    "test-access-key",
                    "test-secret-key")) {
                assertNotNull(client);
            }
        });
    }
}
