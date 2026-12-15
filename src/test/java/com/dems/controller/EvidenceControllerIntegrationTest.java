package com.dems.controller;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.dems.model.Evidence;
import com.dems.model.Role;
import com.dems.model.User;
import com.dems.repository.AccessLogRepository;
import com.dems.repository.EvidenceRepository;
import com.dems.repository.UserRepository;
import com.dems.service.StorageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EvidenceControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EvidenceRepository evidenceRepository;

    @Autowired
    private AccessLogRepository accessLogRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        accessLogRepository.deleteAll();
        evidenceRepository.deleteAll();
        userRepository.deleteAll();

        User investigator = new User();
        investigator.setUsername("inv1");
        investigator.setPasswordHash(passwordEncoder.encode("Secret@123"));
        investigator.setFullName("Test Investigator");
        investigator.setRole(Role.INVESTIGATOR);
        userRepository.save(investigator);

        User admin = new User();
        admin.setUsername("adm1");
        admin.setPasswordHash(passwordEncoder.encode("Secret@123"));
        admin.setFullName("Test Admin");
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
    }

    @Test
    void unauthenticatedApiRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/evidence"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void fullEvidenceLifecycleAndTamperDetection() throws Exception {
        MockMultipartFile evidenceFile = new MockMultipartFile(
            "file",
            "server-auth.log",
            "text/plain",
            "2026-12-14T10:00:00Z Failed login from 10.0.0.5".getBytes(StandardCharsets.UTF_8)
        );

        MvcResult uploadResult = mockMvc.perform(
                multipart("/api/evidence")
                    .file(evidenceFile)
                    .param("caseNumber", "CASE-2026-101")
                    .param("title", "Auth Log Snapshot")
                    .param("description", "Extracted from bastion host")
                    .param("category", "LOG")
                    .with(user("inv1").roles("INVESTIGATOR"))
                    .with(csrf())
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.caseNumber").value("CASE-2026-101"))
            .andExpect(jsonPath("$.sha256Hash", hasLength(64)))
            .andReturn();

        JsonNode created = objectMapper.readTree(uploadResult.getResponse().getContentAsString());
        long evidenceId = created.get("id").asLong();

        // Verify intact
        mockMvc.perform(
                post("/api/evidence/{id}/verify", evidenceId)
                    .with(user("inv1").roles("INVESTIGATOR"))
                    .with(csrf())
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.intact").value(true))
            .andExpect(jsonPath("$.status").value("INTACT"));

        // Export PDF custody report
        MvcResult pdfResult = mockMvc.perform(
                get("/api/reports/evidence/{id}/pdf", evidenceId)
                    .with(user("inv1").roles("INVESTIGATOR"))
            )
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andReturn();
        assertTrue(pdfResult.getResponse().getContentAsByteArray().length > 500);

        // Tamper with stored file on disk and verify detection
        Evidence entity = evidenceRepository.findById(evidenceId).orElseThrow();
        Path storedPath = storageService.resolveSafe(entity.getStoredFilename());
        Files.writeString(storedPath, "TAMPERED CONTENT");

        mockMvc.perform(
                post("/api/evidence/{id}/verify", evidenceId)
                    .with(user("inv1").roles("INVESTIGATOR"))
                    .with(csrf())
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.intact").value(false))
            .andExpect(jsonPath("$.status").value("TAMPERED"));

        // Audit access checks
        mockMvc.perform(get("/api/audit/all").with(user("inv1").roles("INVESTIGATOR")))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/audit/all").with(user("adm1").roles("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))));
    }
}
