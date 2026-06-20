package com.orchestrator.model;

import com.orchestrator.enums.DAGStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "dag_workflow")
public class DAGWorkflow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(length = 2048)
    private String description;

    @Column(length = 1024)
    private String tags;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DAGStatus status;

    private String cronExpression;

    @Column(columnDefinition = "TEXT")
    private String variables;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime lastExecuteTime;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) status = DAGStatus.DRAFT;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
