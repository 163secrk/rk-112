package com.orchestrator.dto;

import com.orchestrator.model.TaskEdge;
import com.orchestrator.model.TaskNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DAGDetailDTO {

    private Long id;
    private String name;
    private String description;
    private String tags;
    private String status;
    private String cronExpression;
    private String variables;
    private java.time.LocalDateTime createdAt;
    private java.time.LocalDateTime updatedAt;
    private List<TaskNode> nodes;
    private List<TaskEdge> edges;
}
