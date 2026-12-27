package com.meddibuddy.upload;

import java.io.IOException;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "neon-s3")
public class NeonImageStorage implements ImageStorage {
    private final S3Client client;
    private final String bucket;

    public NeonImageStorage(
            S3Client client,
            @Value("${NEON_STORAGE_BUCKET}") String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    @Override
    public void store(String filename, MultipartFile file) throws IOException {
        try (var input = file.getInputStream()) {
            client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(filename)
                            .contentType(file.getContentType())
                            .build(),
                    RequestBody.fromInputStream(input, file.getSize()));
        } catch (S3Exception | SdkClientException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Could not save the image to object storage", e);
        }
    }

    public Optional<StoredImage> read(String filename) {
        try {
            ResponseBytes<GetObjectResponse> response = client.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucket).key(filename).build());
            return Optional.of(new StoredImage(
                    response.asByteArray(), response.response().contentType()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        } catch (S3Exception | SdkClientException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Could not retrieve the image from object storage", e);
        }
    }

    public record StoredImage(byte[] content, String contentType) {}
}
