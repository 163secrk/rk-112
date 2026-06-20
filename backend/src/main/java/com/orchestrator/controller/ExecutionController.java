package com.orchestrator.controller;

import com.orchestrator.common.PageResult;
import com.orchestrator.common.Result;
import com.orchestrator.dto.TriggerDTO;
import com.orchestrator.model.ExecutionInstance;
import com.orchestrator.model.ExecutionLog;
import com.orchestrator.model.TaskExecution;
import com.orchestrator.service.WorkflowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/executions")
public class ExecutionController {

    @Autowired
    private WorkflowService workflowService;

    @PostMapping("/trigger")
    public Result<ExecutionInstance> trigger(@RequestBody TriggerDTO dto) {
        return Result.success(workflowService.triggerExecution(dto));
    }

    @GetMapping
    public Result<PageResult<ExecutionInstance>> list(
            @RequestParam(required = false) Long dagId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<ExecutionInstance> page = workflowService.listExecutions(dagId, pageNum, pageSize);
        return Result.success(PageResult.of(page.getContent(), page.getTotalElements(), pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public Result<ExecutionInstance> getDetail(@PathVariable Long id) {
        return Result.success(workflowService.getExecutionDetail(id));
    }

    @GetMapping("/{id}/tasks")
    public Result<List<TaskExecution>> getTaskExecutions(@PathVariable Long id) {
        return Result.success(workflowService.getTaskExecutions(id));
    }

    @GetMapping("/{id}/logs")
    public Result<List<ExecutionLog>> getExecutionLogs(@PathVariable Long id) {
        return Result.success(workflowService.getExecutionLogs(id));
    }

    @GetMapping("/task/{taskExecutionId}/logs")
    public Result<PageResult<ExecutionLog>> getTaskLogs(
            @PathVariable Long taskExecutionId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "50") Integer pageSize) {
        Page<ExecutionLog> page = workflowService.getTaskLogs(taskExecutionId, pageNum, pageSize);
        return Result.success(PageResult.of(page.getContent(), page.getTotalElements(), pageNum, pageSize));
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        workflowService.cancelExecution(id);
        return Result.success();
    }
}
