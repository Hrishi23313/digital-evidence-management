package com.dems.repository;

import com.dems.model.AccessLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AccessLogRepository extends JpaRepository<AccessLog, Long> {

    @Query("""
        SELECT a FROM AccessLog a
        JOIN FETCH a.user
        JOIN FETCH a.evidence
        WHERE a.evidence.id = :evidenceId
        ORDER BY a.accessedAt DESC
        """)
    List<AccessLog> findByEvidenceIdWithDetails(@Param("evidenceId") Long evidenceId);

    @Query("""
        SELECT a FROM AccessLog a
        JOIN FETCH a.user
        JOIN FETCH a.evidence
        ORDER BY a.accessedAt DESC
        """)
    List<AccessLog> findAllWithDetails();
}
