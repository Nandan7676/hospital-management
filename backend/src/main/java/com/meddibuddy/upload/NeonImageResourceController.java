package com.meddibuddy.upload;

import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "neon-s3")
public class NeonImageResourceController {
    private final NeonImageStorage storage;

    public NeonImageResourceController(NeonImageStorage storage) {
        this.storage = storage;
    }

    @GetMapping("/uploads/{filename:.+}")
    public ResponseEntity<byte[]> image(@PathVariable String filename) {
        if (!filename.matches("[0-9a-fA-F-]{36}\\.(jpg|jpeg|png|webp|gif)")) {
            return ResponseEntity.notFound().build();
        }

        return storage.read(filename)
                .map(image -> ResponseEntity.ok()
                        .contentType(image.contentType() == null
                                ? MediaType.APPLICATION_OCTET_STREAM
                                : MediaType.parseMediaType(image.contentType()))
                        .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                        .body(image.content()))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }
}
