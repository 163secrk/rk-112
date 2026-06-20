package com.orchestrator.repository;

import com.orchestrator.model.TaskNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface TaskNodeRepository extends JpaRepository<TaskNode, Long> {

    List<TaskNode> findByDagIdOrderByPositionX(Long dagId);

    @Modifying
    @Transactional
    @Query("DELETE FROM TaskNode t WHERE t.dagId = :dagId")
    void deleteByDagId(Long dagId);
}
