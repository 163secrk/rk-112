package com.orchestrator.controller;

import com.orchestrator.common.PageResult;
import com.orchestrator.common.Result;
import com.orchestrator.dto.DAGDetailDTO;
import com.orchestrator.dto.DAGSaveDTO;
import com.orchestrator.model.DAGWorkflow;
import com.orchestrator.service.WorkflowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/workflows")
public class WorkflowController {

    @Autowired
    private WorkflowService workflowService;

    @GetMapping
    public Result<PageResult<DAGWorkflow>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<DAGWorkflow> page = workflowService.listDAGs(keyword, pageNum, pageSize);
        return Result.success(PageResult.of(page.getContent(), page.getTotalElements(), pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public Result<DAGDetailDTO> getDetail(@PathVariable Long id) {
        return Result.success(workflowService.getDAGDetail(id));
    }

    @PostMapping
    public Result<DAGDetailDTO> save(@RequestBody DAGSaveDTO dto) {
        return Result.success(workflowService.saveDAG(dto));
    }

    @PutMapping("/{id}")
    public Result<DAGDetailDTO> update(@PathVariable Long id, @RequestBody DAGSaveDTO dto) {
        dto.setId(id);
        return Result.success(workflowService.saveDAG(dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workflowService.deleteDAG(id);
        return Result.success();
    }

    @PostMapping("/{id}/publish")
    public Result<DAGDetailDTO> publish(@PathVariable Long id) {
        return Result.success(workflowService.publishDAG(id));
    }
}
