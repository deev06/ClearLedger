package com.clearledger.audit.repository;

import com.clearledger.audit.domain.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
    List<AuditEvent> findByExceptionCaseIdOrderByCreatedAtAsc(UUID exceptionCaseId);
}
