package com.orchestrator.repository;

import com.orchestrator.model.ExecutionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExecutionLogRepository extends JpaRepository<ExecutionLog, Long> {

    List<ExecutionLog> findByExecutionIdOrderByTimestampAsc(Long executionId);

    Page<ExecutionLog> findByTaskExecutionIdOrderByTimestampAsc(Long taskExecutionId, Pageable pageable);
}
