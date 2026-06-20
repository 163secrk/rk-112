package com.orchestrator.model;

import com.orchestrator.enums.TaskType;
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
@Table(name = "task_node")
public class TaskNode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 1024)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskType taskType;

    @Column(columnDefinition = "TEXT")
    private String config;

    @Column(columnDefinition = "TEXT")
    private String variables;

    private Integer positionX;

    private Integer positionY;

    @Column(nullable = false)
    private Long dagId;

    @Column(nullable = false)
    private Integer maxRetryCount;

    @Column(nullable = false)
    private Integer retryIntervalSeconds;

    @Column(nullable = false)
    private Integer timeoutSeconds;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (maxRetryCount == null) maxRetryCount = 3;
        if (retryIntervalSeconds == null) retryIntervalSeconds = 10;
        if (timeoutSeconds == null) timeoutSeconds = 600;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
