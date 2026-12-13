package com.PassageAI.backend.service;

import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Local disk storage for uploaded documents (F9). All paths are resolved under
 * one configured root so a storage key can never escape it.
 */
@Component
public class DocumentStorage {

    private final Path root;

    public DocumentStorage(@Value("${app.documents.storage-dir}") String storageDir) {
        this.root = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    /** Stores the bytes under a random key and returns that key. */
    public String store(byte[] content, String extension) {
        String key = UUID.randomUUID() + extension;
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
        return Files.isRegularFile(resolve(key));
    }

    public Resource load(String key) {
        Path path = resolve(key);
        if (!Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("Document file is missing");
        }
        return new FileSystemResource(path);
    }

    public void delete(String key) {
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
}
