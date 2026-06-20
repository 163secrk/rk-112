package com.orchestrator.controller;

import com.orchestrator.common.Result;
import com.orchestrator.service.WorkflowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private WorkflowService workflowService;

    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        return Result.success(workflowService.getDashboardStats());
    }
}
