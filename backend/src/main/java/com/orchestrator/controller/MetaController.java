package com.orchestrator.controller;

import com.orchestrator.common.Result;
import com.orchestrator.enums.TaskType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/meta")
public class MetaController {

    @GetMapping("/task-types")
    public Result<List<Map<String, Object>>> getTaskTypes() {
        List<Map<String, Object>> types = new ArrayList<>();
        for (TaskType type : TaskType.values()) {
            Map<String, Object> map = new HashMap<>();
            map.put("value", type.name());
            map.put("label", getTypeLabel(type));
            map.put("icon", getTypeIcon(type));
            map.put("color", getTypeColor(type));
            map.put("description", getTypeDescription(type));
            types.add(map);
        }
        return Result.success(types);
    }

    private String getTypeLabel(TaskType type) {
        return switch (type) {
            case SHELL -> "Shell脚本";
            case HTTP -> "HTTP请求";
            case SQL -> "SQL执行";
            case DATA_SYNC -> "数据同步";
            case ML_TRAIN -> "模型训练";
            case ML_PREDICT -> "模型预测";
            case DATA_CLEAN -> "数据清洗";
            case CUSTOM -> "自定义任务";
        };
    }

    private String getTypeIcon(TaskType type) {
        return switch (type) {
            case SHELL -> "icon-terminal";
            case HTTP -> "icon-global";
            case SQL -> "icon-storage";
            case DATA_SYNC -> "icon-swap";
            case ML_TRAIN -> "icon-bulb";
            case ML_PREDICT -> "icon-chart-line";
            case DATA_CLEAN -> "icon-filter";
            case CUSTOM -> "icon-code";
        };
    }

    private String getTypeColor(TaskType type) {
        return switch (type) {
            case SHELL -> "#165DFF";
            case HTTP -> "#00B42A";
            case SQL -> "#722ED1";
            case DATA_SYNC -> "#FF7D00";
            case ML_TRAIN -> "#F53F3F";
            case ML_PREDICT -> "#86909C";
            case DATA_CLEAN -> "#14C9C9";
            case CUSTOM -> "#FF9A2E";
        };
    }

    private String getTypeDescription(TaskType type) {
        return switch (type) {
            case SHELL -> "执行Shell命令或脚本文件";
            case HTTP -> "发送HTTP GET/POST/PUT/DELETE请求";
            case SQL -> "执行SQL查询或更新语句";
            case DATA_SYNC -> "跨数据源数据同步与ETL";
            case ML_TRAIN -> "机器学习模型训练任务";
            case ML_PREDICT -> "机器学习模型批量预测";
            case DATA_CLEAN -> "数据清洗与预处理任务";
            case CUSTOM -> "用户自定义任务类型";
        };
    }
}
