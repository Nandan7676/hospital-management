package com.meddibuddy.upload;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/uploads")
public class ImageUploadController {
    private static final Map<String, Set<String>> EXTENSIONS_BY_TYPE = Map.of(
            "image/jpeg", Set.of(".jpg", ".jpeg"),
            "image/png", Set.of(".png"),
            "image/webp", Set.of(".webp"),
            "image/gif", Set.of(".gif"));

    private final ImageStorage storage;

    public ImageUploadController(ImageStorage storage) {
        this.storage = storage;
    }

    @PostMapping(consumes = "multipart/form-data")
    public Map<String, String> upload(@RequestPart("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an image first");
        }
        if (file.getSize() > 10L * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Image must be 10 MB or smaller");
        }

        String type = file.getContentType();
        if (type == null || !EXTENSIONS_BY_TYPE.containsKey(type.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Use a JPG, PNG, WebP, or GIF image");
        }
        type = type.toLowerCase(Locale.ROOT);

        String original = StringUtils.cleanPath(
                Objects.requireNonNullElse(file.getOriginalFilename(), "photo.jpg"));
        int dot = original.lastIndexOf('.');
        String extension = dot < 0 ? "" : original.substring(dot).toLowerCase(Locale.ROOT);
        if (!EXTENSIONS_BY_TYPE.get(type).contains(extension)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported image file extension");
        }
        try {
            if (!hasMatchingSignature(file, type)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Image content does not match its file type");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Could not read the uploaded image", e);
        }

        String filename = UUID.randomUUID() + extension;
        try {
            storage.store(filename, file);
            return Map.of("url", "/uploads/" + filename);
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the image", e);
        }
    }

    private static boolean hasMatchingSignature(MultipartFile file, String type) throws IOException {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            return switch (type) {
                case "image/jpeg" -> startsWith(header, 0xFF, 0xD8, 0xFF);
                case "image/png" -> startsWith(header, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
                case "image/gif" -> startsWith(header, 0x47, 0x49, 0x46, 0x38)
                        && (startsWith(header, 0x47, 0x49, 0x46, 0x38, 0x37, 0x61)
                                || startsWith(header, 0x47, 0x49, 0x46, 0x38, 0x39, 0x61));
                case "image/webp" -> startsWith(header, 0x52, 0x49, 0x46, 0x46)
                        && header.length >= 12
                        && header[8] == 0x57 && header[9] == 0x45
                        && header[10] == 0x42 && header[11] == 0x50;
                default -> false;
            };
        }
    }

    private static boolean startsWith(byte[] value, int... prefix) {
        if (value.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if ((value[i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
