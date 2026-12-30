package com.PassageAI.backend.service;

import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Document storage for uploaded applicant files (F9).
 *
 * <p>Uses local disk by default for development and tests. When
 * {@code app.documents.supabase-url} and {@code app.documents.supabase-key} are
 * configured (free-tier Supabase Storage), files are stored in a private cloud
 * bucket so uploads survive free container restarts on Render.</p>
 */
@Component
public class DocumentStorage {

    private final Path root;
    private final RestClient supabaseClient;
    private final String supabaseBucket;

    @Autowired
    public DocumentStorage(
            @Value("${app.documents.storage-dir}") String storageDir,
            @Value("${app.documents.supabase-url:}") String supabaseUrl,
            @Value("${app.documents.supabase-key:}") String supabaseKey,
            @Value("${app.documents.supabase-bucket:documents}") String supabaseBucket) {
        this.root = Paths.get(storageDir).toAbsolutePath().normalize();
        this.supabaseBucket = supabaseBucket == null || supabaseBucket.isBlank()
                ? "documents"
                : supabaseBucket.trim();

        if (hasText(supabaseUrl) && hasText(supabaseKey)) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofSeconds(5));
            factory.setReadTimeout(Duration.ofSeconds(20));
            String normalizedUrl = supabaseUrl.trim().replaceAll("/+$", "");
            String trimmedKey = supabaseKey.trim();
            this.supabaseClient = RestClient.builder()
                    .baseUrl(normalizedUrl + "/storage/v1/object")
                    .requestFactory(factory)
                    .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + trimmedKey)
                    .defaultHeader("apikey", trimmedKey)
                    .build();
        } else {
            this.supabaseClient = null;
        }
    }

    /** Convenience constructor for local-disk unit tests. */
    public DocumentStorage(String storageDir) {
        this(storageDir, "", "", "documents");
    }

    /** Package-private constructor for cloud-storage unit tests. */
    DocumentStorage(String storageDir, RestClient supabaseClient, String supabaseBucket) {
        this.root = Paths.get(storageDir).toAbsolutePath().normalize();
        this.supabaseClient = supabaseClient;
        this.supabaseBucket = supabaseBucket;
    }

    public boolean isCloudEnabled() {
        return supabaseClient != null;
    }

    /** Stores the bytes under a random key and returns that key. */
    public String store(byte[] content, String extension) {
        String key = UUID.randomUUID() + extension;
        if (supabaseClient != null) {
            storeInSupabase(key, content);
            return key;
        }
        Path target = resolve(key);
        try {
            Files.createDirectories(root);
            Files.write(target, content);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store the document");
        }
        return key;
    }

    /** Used by document validation (F10); never throws for a missing file. */
    public boolean exists(String key) {
        if (supabaseClient != null) {
            return existsInSupabase(key);
        }
        return Files.isRegularFile(resolve(key));
    }

    public Resource load(String key) {
        if (supabaseClient != null) {
            return loadFromSupabase(key);
        }
        Path path = resolve(key);
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Document file is missing");
        }
        return new FileSystemResource(path);
    }

    public void delete(String key) {
        if (supabaseClient != null) {
            deleteFromSupabase(key);
            return;
        }
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to delete the stored document");
        }
    }

    Path resolve(String key) {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid document storage key");
        }
        return path;
    }

    private void storeInSupabase(String key, byte[] content) {
        validateKey(key);
        try {
            supabaseClient.post()
                    .uri("/{bucket}/{key}", supabaseBucket, key)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header("x-upsert", "true")
                    .body(content)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store the document in cloud storage");
        }
    }

    private boolean existsInSupabase(String key) {
        validateKey(key);
        try {
            supabaseClient.head()
                    .uri("/{bucket}/{key}", supabaseBucket, key)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 400
                    || exception.getStatusCode().value() == 404) {
                return false;
            }
            return false;
        } catch (RestClientException exception) {
            return false;
        }
    }

    private Resource loadFromSupabase(String key) {
        validateKey(key);
        try {
            byte[] bytes = supabaseClient.get()
                    .uri("/{bucket}/{key}", supabaseBucket, key)
                    .retrieve()
                    .body(byte[].class);
            if (bytes == null) {
                throw new ResourceNotFoundException("Document file is missing");
            }
            return new ByteArrayResource(bytes);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 400
                    || exception.getStatusCode().value() == 404) {
                throw new ResourceNotFoundException("Document file is missing");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Unable to download the document from cloud storage");
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Document storage is temporarily unavailable");
        }
    }

    private void deleteFromSupabase(String key) {
        validateKey(key);
        try {
            supabaseClient.delete()
                    .uri("/{bucket}/{key}", supabaseBucket, key)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 400
                    || exception.getStatusCode().value() == 404) {
                return;
            }
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to delete the stored document");
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to delete the stored document");
        }
    }

    private static void validateKey(String key) {
        if (!hasText(key) || key.contains("..") || key.contains("/") || key.contains("\\")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid document storage key");
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
