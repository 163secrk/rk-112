package com.orchestrator.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.orchestrator.model.TaskEdge;
import com.orchestrator.model.TaskNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DAGSaveDTO {

    private Long id;
    private String name;
    private String description;
    private String tags;
    private String cronExpression;
    private String variables;
    private List<TaskNode> nodes;
    private List<TaskEdge> edges;

    @JsonIgnore
    public String getTagsAsString() {
        if (tags == null || tags.trim().isEmpty()) return null;
        return tags.trim();
    }
}
