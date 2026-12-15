package com.dems.repository;

import com.dems.model.Evidence;
import com.dems.model.EvidenceCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface EvidenceRepository extends JpaRepository<Evidence, Long> {

    @Query("""
        SELECT e FROM Evidence e
        JOIN FETCH e.uploadedBy
        WHERE (:includeArchived = true OR e.archived = false)
          AND (:category IS NULL OR e.category = :category)
          AND (:query IS NULL OR :query = '' OR
               LOWER(e.caseNumber) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(e.title) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(e.originalFilename) LIKE LOWER(CONCAT('%', :query, '%')) OR
               LOWER(e.sha256Hash) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY e.uploadedAt DESC
        """)
    List<Evidence> searchEvidence(
        @Param("query") String query,
        @Param("category") EvidenceCategory category,
        @Param("includeArchived") boolean includeArchived
    );

    long countByArchivedFalse();
    long countByArchivedFalseAndLastVerificationIntactTrue();
    long countByArchivedFalseAndLastVerificationIntactFalse();
}
