package com.dems.service;

import com.dems.config.StorageProperties;
import com.dems.exception.InvalidEvidenceException;
import com.dems.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class StorageService {

    private final Path rootLocation;
    private final StorageProperties properties;

    public StorageService(StorageProperties properties) {
        this.properties = properties;
        this.rootLocation = Paths.get(properties.getLocation()).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize evidence storage directory", ex);
        }
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidEvidenceException("Uploaded evidence file must not be empty.");
        }

        String originalName = StringUtils.cleanPath(
            file.getOriginalFilename() != null ? file.getOriginalFilename() : "evidence.bin"
        );
        if (originalName.contains("..")) {
            throw new InvalidEvidenceException("Invalid file path sequence in filename.");
        }

        String extension = extractExtension(originalName);
        if (!extension.isEmpty() && !properties.getAllowedExtensions().contains(extension)) {
            throw new InvalidEvidenceException("File type '." + extension + "' is not permitted.");
        }

        String storedFilename = extension.isEmpty()
            ? UUID.randomUUID().toString()
            : UUID.randomUUID() + "." + extension;

        Path destination = resolveSafe(storedFilename);
        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store evidence file.", ex);
        }
        return storedFilename;
    }

    public Path resolveSafe(String storedFilename) {
        Path resolved = rootLocation.resolve(storedFilename).normalize();
        if (!resolved.startsWith(rootLocation)) {
            throw new InvalidEvidenceException("Cannot access file outside storage root.");
        }
        return resolved;
    }

    public Resource loadAsResource(String storedFilename) {
        Path file = resolveSafe(storedFilename);
        if (!Files.exists(file) || !Files.isReadable(file)) {
            throw new ResourceNotFoundException("Evidence file is missing from storage.");
        }
        try {
            return new UrlResource(file.toUri());
        } catch (MalformedURLException ex) {
            throw new IllegalStateException("Failed to read stored evidence file.", ex);
        }
    }

    private String extractExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot < 0 || lastDot == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }
}
