package com.meddibuddy.upload;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalImageStorage implements ImageStorage {
    private final Path uploadDirectory;

    public LocalImageStorage(@Value("${app.upload-dir:uploads}") String directory) {
        uploadDirectory = Paths.get(directory).toAbsolutePath().normalize();
    }

    @Override
    public void store(String filename, MultipartFile file) throws IOException {
        Files.createDirectories(uploadDirectory);
        Path destination = uploadDirectory.resolve(filename).normalize();
        if (!destination.startsWith(uploadDirectory)) {
            throw new IOException("Invalid image filename");
        }
        file.transferTo(destination);
    }
}
