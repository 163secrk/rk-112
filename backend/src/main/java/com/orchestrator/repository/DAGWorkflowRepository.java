package com.orchestrator.repository;

import com.orchestrator.enums.DAGStatus;
import com.orchestrator.model.DAGWorkflow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DAGWorkflowRepository extends JpaRepository<DAGWorkflow, Long> {

    Page<DAGWorkflow> findByNameContainingIgnoreCase(String name, Pageable pageable);

    List<DAGWorkflow> findByStatus(DAGStatus status);

    boolean existsByName(String name);
}
