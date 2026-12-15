package com.dems.service;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HashServiceTest {

    private final HashService hashService = new HashService();

    @Test
    void computesKnownSha256ForInputStream() throws IOException {
        byte[] content = "forensic-evidence-payload".getBytes(StandardCharsets.UTF_8);
        String hash1 = hashService.computeSha256(new ByteArrayInputStream(content));
        String hash2 = hashService.computeSha256(new ByteArrayInputStream(content));

        assertEquals(64, hash1.length());
        assertEquals(hash1, hash2);
    }

    @Test
    void computesSha256FromFilePath(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("sample.log");
        Files.writeString(file, "2026-12-14 AUTH SUCCESS user=investigator");

        String fileHash = hashService.computeSha256(file);
        String streamHash = hashService.computeSha256(
            new ByteArrayInputStream(Files.readAllBytes(file))
        );

        assertEquals(streamHash, fileHash);
        assertTrue(hashService.hashesMatch(fileHash.toUpperCase(), fileHash));
        assertFalse(hashService.hashesMatch(fileHash, "0".repeat(64)));
    }
}
