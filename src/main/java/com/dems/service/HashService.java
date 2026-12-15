package com.dems.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Service;

@Service
public class HashService {

    private static final int BUFFER_SIZE = 8192;

    public String computeSha256(InputStream inputStream) throws IOException {
        MessageDigest digest = createDigest();
        byte[] buffer = new byte[BUFFER_SIZE];
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            digest.update(buffer, 0, bytesRead);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    public String computeSha256(Path filePath) throws IOException {
        try (InputStream in = Files.newInputStream(filePath)) {
            return computeSha256(in);
        }
    }

    public boolean hashesMatch(String expectedHex, String actualHex) {
        if (expectedHex == null || actualHex == null) {
            return false;
        }
        return MessageDigest.isEqual(
            expectedHex.toLowerCase().getBytes(StandardCharsets.UTF_8),
            actualHex.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    private MessageDigest createDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
