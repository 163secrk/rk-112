package com.orchestrator.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orchestrator.enums.ExecutionStatus;
import com.orchestrator.enums.TaskStatus;
import com.orchestrator.model.*;
import com.orchestrator.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TaskOrchestratorService {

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
    private ObjectMapper objectMapper;

    private static final Pattern VAR_PATTERN = Pattern.compile("\\$\\{([A-Za-z_][A-Za-z0-9_]*)\\}");

    @Value("${task.orchestrator.max-retry-count:3}")
    private int maxRetryCount;

    @Value("${task.orchestrator.retry-interval-seconds:10}")
    private int retryIntervalSeconds;

    @Value("${task.orchestrator.execution-timeout-seconds:600}")
    private int executionTimeoutSeconds;

    private final Map<Long, ExecutorService> executionExecutors = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> executionCancelled = new ConcurrentHashMap<>();

    @Async("taskExecutor")
    public void executeDAG(Long executionId) {
        log.info("Starting DAG execution, executionId={}", executionId);

        ExecutionInstance instance = executionInstanceRepository.findById(executionId).orElse(null);
        if (instance == null) {
            log.error("Execution instance not found: {}", executionId);
            return;
        }

        try {
            instance.setStatus(ExecutionStatus.RUNNING);
            instance.setStartTime(LocalDateTime.now());
            executionInstanceRepository.save(instance);

            addLog(executionId, null, "INFO", "DAG execution started for workflow: " + instance.getDagName());

            List<TaskNode> nodes = taskNodeRepository.findByDagIdOrderByPositionX(instance.getDagId());
            List<TaskEdge> edges = taskEdgeRepository.findByDagId(instance.getDagId());

            DAGWorkflow dag = dagWorkflowRepository.findById(instance.getDagId()).orElse(null);
            Map<String, String> globalVariables = parseVariables(dag != null ? dag.getVariables() : null);
            if (!globalVariables.isEmpty()) {
                addLog(executionId, null, "INFO",
                        "Loaded global variables: " + globalVariables.keySet());
            }

            if (nodes.isEmpty()) {
                addLog(executionId, null, "WARN", "No task nodes found in DAG");
                completeExecution(executionId, ExecutionStatus.SUCCESS, null);
                return;
            }

            Map<Long, TaskNode> nodeMap = nodes.stream().collect(Collectors.toMap(TaskNode::getId, n -> n));
            Map<Long, List<Long>> incomingEdges = new HashMap<>();
            Map<Long, List<Long>> outgoingEdges = new HashMap<>();

            for (TaskNode node : nodes) {
                incomingEdges.put(node.getId(), new ArrayList<>());
                outgoingEdges.put(node.getId(), new ArrayList<>());
            }

            for (TaskEdge edge : edges) {
                incomingEdges.getOrDefault(edge.getTargetNodeId(), new ArrayList<>()).add(edge.getSourceNodeId());
                outgoingEdges.getOrDefault(edge.getSourceNodeId(), new ArrayList<>()).add(edge.getTargetNodeId());
            }

            Map<Long, TaskExecution> taskExecutions = new ConcurrentHashMap<>();
            for (TaskNode node : nodes) {
                TaskExecution te = TaskExecution.builder()
                        .executionId(executionId)
                        .taskNodeId(node.getId())
                        .taskName(node.getName())
                        .status(TaskStatus.PENDING)
                        .retryCount(0)
                        .build();
                taskExecutions.put(node.getId(), taskExecutionRepository.save(te));
            }

            ExecutorService executor = Executors.newFixedThreadPool(Math.min(nodes.size(), 10));
            executionExecutors.put(executionId, executor);
            executionCancelled.put(executionId, false);

            Set<Long> completedNodes = ConcurrentHashMap.newKeySet();
            Set<Long> runningNodes = ConcurrentHashMap.newKeySet();
            CountDownLatch completionLatch = new CountDownLatch(1);

            scheduleReadyTasks(nodeMap, incomingEdges, taskExecutions, completedNodes, runningNodes,
                    executor, executionId, completionLatch, globalVariables);

            boolean completed = completionLatch.await(executionTimeoutSeconds, TimeUnit.SECONDS);
            executor.shutdownNow();
            executionExecutors.remove(executionId);

            if (executionCancelled.getOrDefault(executionId, false)) {
                completeExecution(executionId, ExecutionStatus.CANCELLED, "Execution was cancelled");
                return;
            }

            if (!completed) {
                completeExecution(executionId, ExecutionStatus.FAILED, "DAG execution timed out");
                return;
            }

            long successCount = completedNodes.stream()
                    .filter(id -> taskExecutions.get(id).getStatus() == TaskStatus.SUCCESS)
                    .count();
            long failedCount = completedNodes.stream()
                    .filter(id -> taskExecutions.get(id).getStatus() == TaskStatus.FAILED
                            || taskExecutions.get(id).getStatus() == TaskStatus.TIMEOUT)
                    .count();

            if (failedCount > 0 && successCount > 0) {
                completeExecution(executionId, ExecutionStatus.PARTIAL_SUCCESS,
                        "Partial success: " + successCount + " succeeded, " + failedCount + " failed");
            } else if (failedCount > 0) {
                completeExecution(executionId, ExecutionStatus.FAILED, "All tasks failed or some tasks failed");
            } else {
                completeExecution(executionId, ExecutionStatus.SUCCESS, null);
            }

        } catch (Exception e) {
            log.error("DAG execution failed, executionId={}", executionId, e);
            completeExecution(executionId, ExecutionStatus.FAILED, e.getMessage());
        }
    }

    private void scheduleReadyTasks(Map<Long, TaskNode> nodeMap,
                                    Map<Long, List<Long>> incomingEdges,
                                    Map<Long, TaskExecution> taskExecutions,
                                    Set<Long> completedNodes,
                                    Set<Long> runningNodes,
                                    ExecutorService executor,
                                    Long executionId,
                                    CountDownLatch completionLatch,
                                    Map<String, String> globalVariables) {
        boolean foundReady = false;

        for (Map.Entry<Long, TaskNode> entry : nodeMap.entrySet()) {
            Long nodeId = entry.getKey();
            if (completedNodes.contains(nodeId) || runningNodes.contains(nodeId)) {
                continue;
            }

            List<Long> dependencies = incomingEdges.getOrDefault(nodeId, Collections.emptyList());
            boolean allDepsComplete = dependencies.stream().allMatch(completedNodes::contains);
            boolean hasFailedDep = dependencies.stream()
                    .anyMatch(depId -> {
                        TaskExecution depTe = taskExecutions.get(depId);
                        return depTe != null && (depTe.getStatus() == TaskStatus.FAILED
                                || depTe.getStatus() == TaskStatus.TIMEOUT
                                || depTe.getStatus() == TaskStatus.CANCELLED);
                    });

            if (hasFailedDep) {
                TaskExecution te = taskExecutions.get(nodeId);
                te.setStatus(TaskStatus.SKIPPED);
                taskExecutionRepository.save(te);
                completedNodes.add(nodeId);
                addLog(executionId, te.getId(), "WARN", "Task skipped due to upstream dependency failure");
                foundReady = true;
                continue;
            }

            if (allDepsComplete) {
                foundReady = true;
                runningNodes.add(nodeId);
                TaskNode node = entry.getValue();
                TaskExecution te = taskExecutions.get(nodeId);

                executor.submit(() -> {
                    try {
                        executeTaskWithRetry(node, te, taskExecutions, executionId, globalVariables);
                    } catch (Exception e) {
                        log.error("Task execution error", e);
                        te.setStatus(TaskStatus.FAILED);
                        te.setErrorMessage(e.getMessage());
                        taskExecutionRepository.save(te);
                    } finally {
                        runningNodes.remove(nodeId);
                        completedNodes.add(nodeId);

                        if (completedNodes.size() == nodeMap.size()) {
                            completionLatch.countDown();
                        } else {
                            scheduleReadyTasks(nodeMap, incomingEdges, taskExecutions,
                                    completedNodes, runningNodes, executor, executionId, completionLatch, globalVariables);
                        }
                    }
                });
            }
        }

        if (!foundReady && runningNodes.isEmpty() && completedNodes.size() < nodeMap.size()) {
            addLog(executionId, null, "ERROR", "Deadlock detected: no runnable tasks but some tasks not completed");
            completionLatch.countDown();
        }
    }

    private void executeTaskWithRetry(TaskNode node, TaskExecution te,
                                      Map<Long, TaskExecution> taskExecutions,
                                      Long executionId,
                                      Map<String, String> globalVariables) throws InterruptedException {
        int retryCount = 0;
        int maxRetries = node.getMaxRetryCount() != null ? node.getMaxRetryCount() : maxRetryCount;
        int retryInterval = node.getRetryIntervalSeconds() != null ? node.getRetryIntervalSeconds() : retryIntervalSeconds;

        while (retryCount <= maxRetries) {
            if (executionCancelled.getOrDefault(executionId, false)) {
                te.setStatus(TaskStatus.CANCELLED);
                taskExecutionRepository.save(te);
                addLog(executionId, te.getId(), "WARN", "Task cancelled");
                return;
            }

            te.setStatus(retryCount > 0 ? TaskStatus.RETRYING : TaskStatus.RUNNING);
            te.setStartTime(LocalDateTime.now());
            te.setRetryCount(retryCount);
            taskExecutionRepository.save(te);
            taskExecutions.put(node.getId(), te);

            addLog(executionId, te.getId(), "INFO",
                    (retryCount > 0 ? "Retry " + retryCount + ": " : "") + "Executing task: " + node.getName());

            try {
                boolean success = executeSingleTask(node, te, globalVariables);
                te.setEndTime(LocalDateTime.now());

                if (success) {
                    te.setStatus(TaskStatus.SUCCESS);
                    taskExecutionRepository.save(te);
                    addLog(executionId, te.getId(), "INFO", "Task completed successfully");
                    return;
                } else {
                    throw new RuntimeException("Task returned failure status");
                }
            } catch (Exception e) {
                te.setEndTime(LocalDateTime.now());
                te.setErrorMessage(e.getMessage());
                addLog(executionId, te.getId(), "ERROR", "Task failed: " + e.getMessage());

                if (retryCount >= maxRetries) {
                    te.setStatus(TaskStatus.FAILED);
                    taskExecutionRepository.save(te);
                    addLog(executionId, te.getId(), "ERROR",
                            "Task failed after " + maxRetries + " retries, marking as FAILED");
                    return;
                }

                addLog(executionId, te.getId(), "WARN",
                        "Task failed, will retry in " + retryInterval + "s (attempt " + (retryCount + 1) + "/" + maxRetries + ")");
                taskExecutionRepository.save(te);
                Thread.sleep(retryInterval * 1000L);
                retryCount++;
            }
        }
    }

    private boolean executeSingleTask(TaskNode node, TaskExecution te, Map<String, String> globalVariables) {
        addLog(te.getExecutionId(), te.getId(), "INFO",
                "Task type: " + node.getTaskType() + ", NodeId: " + node.getId());

        Map<String, String> nodeVariables = parseVariables(node.getVariables());
        Map<String, String> mergedVariables = new LinkedHashMap<>(globalVariables);
        mergedVariables.putAll(nodeVariables);

        if (!mergedVariables.isEmpty()) {
            List<String> overridden = nodeVariables.keySet().stream()
                    .filter(globalVariables::containsKey)
                    .collect(Collectors.toList());
            addLog(te.getExecutionId(), te.getId(), "INFO",
                    "Effective variables for task '" + node.getName() + "': " + mergedVariables.keySet()
                            + (overridden.isEmpty() ? "" : " (node overrides: " + overridden + ")"));
        }

        String resolvedConfig = resolveVariables(node.getConfig(), mergedVariables);
        if (node.getConfig() != null && !node.getConfig().isBlank()) {
            addLog(te.getExecutionId(), te.getId(), "INFO",
                    "Resolved task config: " + resolvedConfig);
        }

        Random random = new Random();
        int duration = 1000 + random.nextInt(3000);

        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }

        double successRate = 0.85;
        boolean success = random.nextDouble() < successRate;

        if (success) {
            String resultData = String.format("""
                {
                  "taskId": %d,
                  "taskName": "%s",
                  "taskType": "%s",
                  "durationMs": %d,
                  "output": {
                    "recordsProcessed": %d,
                    "status": "completed",
                    "timestamp": "%s"
                  }
                }""",
                    node.getId(), node.getName(), node.getTaskType(),
                    duration, random.nextInt(10000), LocalDateTime.now());
            te.setResultData(resultData);
        } else {
            throw new RuntimeException("Simulated task execution failure for demo purposes");
        }

        return success;
    }

    private Map<String, String> parseVariables(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            Map<String, String> map = objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
            return new LinkedHashMap<>(map);
        } catch (Exception e) {
            log.warn("Failed to parse variables JSON: {}", json, e);
            return new LinkedHashMap<>();
        }
    }

    private String resolveVariables(String config, Map<String, String> variables) {
        if (config == null || config.isEmpty() || variables.isEmpty()) {
            return config;
        }
        Matcher matcher = VAR_PATTERN.matcher(config);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String replacement = variables.getOrDefault(key, matcher.group(0));
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public void cancelExecution(Long executionId) {
        executionCancelled.put(executionId, true);
        ExecutorService executor = executionExecutors.get(executionId);
        if (executor != null) {
            executor.shutdownNow();
        }

        ExecutionInstance instance = executionInstanceRepository.findById(executionId).orElse(null);
        if (instance != null) {
            instance.setStatus(ExecutionStatus.CANCELLED);
            instance.setEndTime(LocalDateTime.now());
            executionInstanceRepository.save(instance);
            addLog(executionId, null, "WARN", "Execution cancelled by user");
        }

        List<TaskExecution> taskExecutions = taskExecutionRepository.findByExecutionIdOrderByIdAsc(executionId);
        for (TaskExecution te : taskExecutions) {
            if (te.getStatus() == TaskStatus.RUNNING || te.getStatus() == TaskStatus.PENDING || te.getStatus() == TaskStatus.RETRYING) {
                te.setStatus(TaskStatus.CANCELLED);
                te.setEndTime(LocalDateTime.now());
                taskExecutionRepository.save(te);
            }
        }
    }

    private void completeExecution(Long executionId, ExecutionStatus status, String errorMessage) {
        ExecutionInstance instance = executionInstanceRepository.findById(executionId).orElse(null);
        if (instance != null) {
            instance.setStatus(status);
            instance.setEndTime(LocalDateTime.now());
            instance.setErrorMessage(errorMessage);
            executionInstanceRepository.save(instance);

            DAGWorkflow dag = dagWorkflowRepository.findById(instance.getDagId()).orElse(null);
            if (dag != null) {
                dag.setLastExecuteTime(LocalDateTime.now());
                dagWorkflowRepository.save(dag);
            }

            addLog(executionId, null, status == ExecutionStatus.SUCCESS ? "INFO" : "ERROR",
                    "DAG execution finished with status: " + status + (errorMessage != null ? " - " + errorMessage : ""));
        }
        log.info("DAG execution completed, executionId={}, status={}", executionId, status);
    }

    private void addLog(Long executionId, Long taskExecutionId, String level, String message) {
        try {
            ExecutionLog logEntry = ExecutionLog.builder()
                    .executionId(executionId)
                    .taskExecutionId(taskExecutionId)
                    .logLevel(level)
                    .message(message)
                    .build();
            executionLogRepository.save(logEntry);
        } catch (Exception e) {
            log.error("Failed to save execution log", e);
        }
    }

    public Map<String, Object> getEngineStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("activeExecutions", executionExecutors.size());
        stats.put("totalDAGs", dagWorkflowRepository.count());
        stats.put("totalExecutions", executionInstanceRepository.count());
        return stats;
    }
}
