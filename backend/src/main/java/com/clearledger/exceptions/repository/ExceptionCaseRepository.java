package com.clearledger.exceptions.repository;

import com.clearledger.exceptions.domain.ExceptionCase;
import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.domain.ExceptionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExceptionCaseRepository extends JpaRepository<ExceptionCase, UUID> {
    List<ExceptionCase> findByRunId(UUID runId);
    Optional<ExceptionCase> findByResultId(UUID resultId);

    @Query("SELECT e FROM ExceptionCase e WHERE " +
           "(:status IS NULL OR e.status = :status) AND " +
           "(:type IS NULL OR e.type = :type) AND " +
           "(:runId IS NULL OR e.runId = :runId) AND " +
           "(:query IS NULL OR LOWER(e.tradeRef) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "ORDER BY e.createdAt DESC")
    Page<ExceptionCase> findFiltered(
            @Param("status") ExceptionStatus status,
            @Param("type") ExceptionType type,
            @Param("runId") UUID runId,
            @Param("query") String query,
            Pageable pageable
    );

    long countByStatusNot(ExceptionStatus status);
    long countByStatus(ExceptionStatus status);
}
