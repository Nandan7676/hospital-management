package com.meddibuddy.upload;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

public interface ImageStorage {
    void store(String filename, MultipartFile file) throws IOException;
}
