package com.dems.service;

import static org.junit.jupiter.api.Assertions.*;

import com.dems.config.StorageProperties;
import com.dems.exception.InvalidEvidenceException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class StorageServiceTest {

    @Test
    void storesValidFileAndRejectsDisallowedExtension(@TempDir Path tempDir) {
        StorageProperties props = new StorageProperties();
        props.setLocation(tempDir.toString());
        StorageService service = new StorageService(props);
        service.init();

        MockMultipartFile validFile = new MockMultipartFile(
            "file", "firewall.log", "text/plain", "log-line".getBytes(StandardCharsets.UTF_8)
        );
        String storedName = service.store(validFile);
        assertTrue(Files.exists(service.resolveSafe(storedName)));

        MockMultipartFile badExt = new MockMultipartFile(
            "file", "malware.exe", "application/octet-stream", new byte[]{1, 2, 3}
        );
        assertThrows(InvalidEvidenceException.class, () -> service.store(badExt));

        MockMultipartFile traversal = new MockMultipartFile(
            "file", "../../etc/passwd.txt", "text/plain", new byte[]{1, 2, 3}
        );
        assertThrows(InvalidEvidenceException.class, () -> service.store(traversal));
    }
}
