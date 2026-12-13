package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.PassageAI.backend.exception.ApiException;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

class DocumentStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void storesLoadsAndDeletesAFileUnderTheRoot() {
        DocumentStorage storage = new DocumentStorage(tempDir.toString());

        String key = storage.store("hello".getBytes(StandardCharsets.UTF_8), ".txt");

        assertThat(key).endsWith(".txt");
        assertThat(tempDir.resolve(key)).exists();
        assertThat(storage.load(key).exists()).isTrue();
        assertThat(storage.exists(key)).isTrue();
        assertThat(tempDir.resolve(key).getParent()).isEqualTo(tempDir.toAbsolutePath().normalize());

        storage.delete(key);

        assertThat(tempDir.resolve(key)).doesNotExist();
        assertThat(storage.exists(key)).isFalse();
    }

    @Test
    void deletingAMissingFileIsANoOp() {
        DocumentStorage storage = new DocumentStorage(tempDir.toString());

        storage.delete("does-not-exist.pdf");

        assertThat(tempDir.resolve("does-not-exist.pdf")).doesNotExist();
    }

    @Test
    void resolveRejectsPathTraversal() {
        DocumentStorage storage = new DocumentStorage(tempDir.toString());

        ApiException exception = assertThrows(ApiException.class,
                () -> storage.resolve("../../etc/passwd"));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void loadingAMissingFileReturns404() {
        DocumentStorage storage = new DocumentStorage(tempDir.toString());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> storage.load("missing.pdf"));

        assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void keepsFilesInsideANestedRoot() throws Exception {
        Path nested = tempDir.resolve("nested/documents");
        DocumentStorage storage = new DocumentStorage(nested.toString());

        String key = storage.store(new byte[] {1, 2, 3}, ".bin");

        assertThat(Files.exists(nested.resolve(key))).isTrue();
    }
}
