package com.meddibuddy.config;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class UploadWebConfig implements WebMvcConfigurer {
    private final String uploadDirectory;

    public UploadWebConfig(@Value("${app.upload-dir:uploads}") String directory) {
        Path path = Paths.get(directory).toAbsolutePath().normalize();
        uploadDirectory = path.toUri().toString();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = uploadDirectory.endsWith("/") ? uploadDirectory : uploadDirectory + "/";
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
