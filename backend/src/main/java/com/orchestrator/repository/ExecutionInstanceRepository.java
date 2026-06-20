package com.orchestrator.repository;

import com.orchestrator.model.ExecutionInstance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExecutionInstanceRepository extends JpaRepository<ExecutionInstance, Long> {

    Page<ExecutionInstance> findByDagIdOrderByCreatedAtDesc(Long dagId, Pageable pageable);

    List<ExecutionInstance> findTop10ByOrderByCreatedAtDesc();
}
