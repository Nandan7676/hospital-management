package com.meddibuddy.upload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class ImageUploadControllerTest {
    @Test
    void acceptsImageWithMatchingTypeExtensionAndSignature() {
        AtomicReference<String> storedFilename = new AtomicReference<>();
        ImageUploadController controller =
                new ImageUploadController((filename, file) -> storedFilename.set(filename));
        byte[] pngSignature = {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        };
        MockMultipartFile file =
                new MockMultipartFile("file", "profile.png", "image/png", pngSignature);

        var response = controller.upload(file);

        assertEquals("/uploads/" + storedFilename.get(), response.get("url"));
        assertEquals(".png", storedFilename.get().substring(storedFilename.get().lastIndexOf('.')));
    }

    @Test
    void rejectsAnImageWithSpoofedContentType() {
        ImageUploadController controller = new ImageUploadController((filename, file) -> {
            throw new AssertionError("Invalid image must not be stored");
        });
        MockMultipartFile file =
                new MockMultipartFile("file", "profile.png", "image/png", "not a PNG".getBytes());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.upload(file));

        assertEquals(400, exception.getStatusCode().value());
    }
}
