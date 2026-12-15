package com.dems.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "dems.storage")
public class StorageProperties {

    private String location = "./evidence-storage";
    private List<String> allowedExtensions = List.of(
        "pdf", "doc", "docx", "txt", "log", "csv", "json", "xml",
        "png", "jpg", "jpeg", "gif", "bmp", "zip"
    );

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public List<String> getAllowedExtensions() {
        return allowedExtensions;
    }

    public void setAllowedExtensions(List<String> allowedExtensions) {
        this.allowedExtensions = allowedExtensions;
    }
}
