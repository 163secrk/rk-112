package com.orchestrator.service;

import com.orchestrator.dto.DAGDetailDTO;
import com.orchestrator.dto.DAGSaveDTO;
import com.orchestrator.dto.TriggerDTO;
import com.orchestrator.enums.DAGStatus;
import com.orchestrator.enums.ExecutionStatus;
import com.orchestrator.model.*;
import com.orchestrator.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class WorkflowService {

    @Autowired
    private DAGWorkflowRepository dagWorkflowRepository;

    @Autowired
    private TaskNodeRepository taskNodeRepository;

    @Autowired
    private TaskEdgeRepository taskEdgeRepository;

    @Autowired
    private ExecutionInstanceRepository executionInstanceRepository;

    @Autowired
    private TaskExecutionRepository taskExecutionRepository;

    @Autowired
    private ExecutionLogRepository executionLogRepository;

    @Autowired
    private TaskOrchestratorService orchestratorService;

    public Page<DAGWorkflow> listDAGs(String keyword, Integer pageNum, Integer pageSize) {
        Pageable pageable = PageRequest.of(pageNum - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (keyword != null && !keyword.isEmpty()) {
            return dagWorkflowRepository.findByNameContainingIgnoreCase(keyword, pageable);
        }
        return dagWorkflowRepository.findAll(pageable);
    }

    public DAGDetailDTO getDAGDetail(Long id) {
        DAGWorkflow dag = dagWorkflowRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("DAG not found: " + id));

        List<TaskNode> nodes = taskNodeRepository.findByDagIdOrderByPositionX(id);
        List<TaskEdge> edges = taskEdgeRepository.findByDagId(id);

        DAGDetailDTO dto = DAGDetailDTO.builder()
                .id(dag.getId())
                .name(dag.getName())
                .description(dag.getDescription())
                .status(dag.getStatus().name())
                .cronExpression(dag.getCronExpression())
                .variables(dag.getVariables())
                .createdAt(dag.getCreatedAt())
                .updatedAt(dag.getUpdatedAt())
                .nodes(nodes)
                .edges(edges)
                .build();
        dto.setTagsFromString(dag.getTags());
        return dto;
    }

    @Transactional
    public DAGDetailDTO saveDAG(DAGSaveDTO dto) {
        DAGWorkflow dag;
        if (dto.getId() != null) {
            dag = dagWorkflowRepository.findById(dto.getId())
                    .orElseThrow(() -> new RuntimeException("DAG not found: " + dto.getId()));
            dag.setName(dto.getName());
            dag.setDescription(dto.getDescription());
            dag.setTags(dto.getTagsAsString());
            dag.setCronExpression(dto.getCronExpression());
            dag.setVariables(dto.getVariables());
        } else {
            if (dagWorkflowRepository.existsByName(dto.getName())) {
                throw new RuntimeException("DAG name already exists: " + dto.getName());
            }
            dag = DAGWorkflow.builder()
                    .name(dto.getName())
                    .description(dto.getDescription())
                    .tags(dto.getTagsAsString())
                    .cronExpression(dto.getCronExpression())
                    .variables(dto.getVariables())
                    .status(DAGStatus.DRAFT)
                    .build();
        }
        dag = dagWorkflowRepository.save(dag);

        taskNodeRepository.deleteByDagId(dag.getId());
        taskEdgeRepository.deleteByDagId(dag.getId());

        Map<Long, Long> nodeIdMapping = new HashMap<>();
        if (dto.getNodes() != null) {
            for (TaskNode node : dto.getNodes()) {
                Long oldId = node.getId();
                node.setId(null);
                node.setDagId(dag.getId());
                node.setCreatedAt(null);
                node.setUpdatedAt(null);
                TaskNode saved = taskNodeRepository.save(node);
                if (oldId != null) {
                    nodeIdMapping.put(oldId, saved.getId());
                }
            }
        }

        if (dto.getEdges() != null) {
            for (TaskEdge edge : dto.getEdges()) {
                edge.setId(null);
                edge.setDagId(dag.getId());
                edge.setCreatedAt(null);
                Long newSourceId = nodeIdMapping.getOrDefault(edge.getSourceNodeId(), edge.getSourceNodeId());
                Long newTargetId = nodeIdMapping.getOrDefault(edge.getTargetNodeId(), edge.getTargetNodeId());
                edge.setSourceNodeId(newSourceId);
                edge.setTargetNodeId(newTargetId);
                taskEdgeRepository.save(edge);
            }
        }

        return getDAGDetail(dag.getId());
    }

    @Transactional
    public void deleteDAG(Long id) {
        taskNodeRepository.deleteByDagId(id);
        taskEdgeRepository.deleteByDagId(id);
        dagWorkflowRepository.deleteById(id);
    }

    public DAGDetailDTO publishDAG(Long id) {
        DAGWorkflow dag = dagWorkflowRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("DAG not found: " + id));
        dag.setStatus(DAGStatus.PUBLISHED);
        dagWorkflowRepository.save(dag);
        return getDAGDetail(id);
    }

    public ExecutionInstance triggerExecution(TriggerDTO dto) {
        DAGWorkflow dag = dagWorkflowRepository.findById(dto.getDagId())
                .orElseThrow(() -> new RuntimeException("DAG not found: " + dto.getDagId()));

        ExecutionInstance instance = ExecutionInstance.builder()
                .dagId(dag.getId())
                .dagName(dag.getName())
                .status(ExecutionStatus.PENDING)
                .executionParams(dto.getExecutionParams())
                .triggerType("MANUAL")
                .triggeredBy(dto.getTriggeredBy() != null ? dto.getTriggeredBy() : "system")
                .build();
        instance = executionInstanceRepository.save(instance);

        orchestratorService.executeDAG(instance.getId());

        return instance;
    }

    public void cancelExecution(Long executionId) {
        orchestratorService.cancelExecution(executionId);
    }

    public Page<ExecutionInstance> listExecutions(Long dagId, Integer pageNum, Integer pageSize) {
        Pageable pageable = PageRequest.of(pageNum - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (dagId != null) {
            return executionInstanceRepository.findByDagIdOrderByCreatedAtDesc(dagId, pageable);
        }
        return executionInstanceRepository.findAll(pageable);
    }

    public ExecutionInstance getExecutionDetail(Long id) {
        return executionInstanceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Execution not found: " + id));
    }

    public List<TaskExecution> getTaskExecutions(Long executionId) {
        return taskExecutionRepository.findByExecutionIdOrderByIdAsc(executionId);
    }

    public List<ExecutionLog> getExecutionLogs(Long executionId) {
        return executionLogRepository.findByExecutionIdOrderByTimestampAsc(executionId);
    }

    public Page<ExecutionLog> getTaskLogs(Long taskExecutionId, Integer pageNum, Integer pageSize) {
        Pageable pageable = PageRequest.of(pageNum - 1, pageSize);
        return executionLogRepository.findByTaskExecutionIdOrderByTimestampAsc(taskExecutionId, pageable);
    }

    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalDAGs = dagWorkflowRepository.count();
        long totalExecutions = executionInstanceRepository.count();

        List<ExecutionInstance> recentExecutions = executionInstanceRepository.findTop10ByOrderByCreatedAtDesc();
        long successCount = recentExecutions.stream()
                .filter(e -> e.getStatus() == ExecutionStatus.SUCCESS).count();
        long failedCount = recentExecutions.stream()
                .filter(e -> e.getStatus() == ExecutionStatus.FAILED || e.getStatus() == ExecutionStatus.PARTIAL_SUCCESS).count();
        long runningCount = recentExecutions.stream()
                .filter(e -> e.getStatus() == ExecutionStatus.RUNNING || e.getStatus() == ExecutionStatus.PENDING).count();

        stats.put("totalDAGs", totalDAGs);
        stats.put("totalExecutions", totalExecutions);
        stats.put("recentSuccessCount", successCount);
        stats.put("recentFailedCount", failedCount);
        stats.put("runningCount", runningCount);
        stats.put("recentExecutions", recentExecutions);
        stats.put("engineStats", orchestratorService.getEngineStats());

        return stats;
    }
}
