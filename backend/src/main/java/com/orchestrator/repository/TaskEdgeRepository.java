package com.orchestrator.repository;

import com.orchestrator.model.TaskEdge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface TaskEdgeRepository extends JpaRepository<TaskEdge, Long> {

    List<TaskEdge> findByDagId(Long dagId);

    @Modifying
    @Transactional
    @Query("DELETE FROM TaskEdge t WHERE t.dagId = :dagId")
    void deleteByDagId(Long dagId);
}
