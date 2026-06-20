package com.orchestrator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class TaskOrchestratorApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskOrchestratorApplication.class, args);
        System.out.println("""
            ╔══════════════════════════════════════════════════════════════╗
            ║       Distributed Task Orchestration Engine Started         ║
            ║       Self-Healing Execution Engine v1.0.0                  ║
            ║       API: http://localhost:8112/api                        ║
            ╚══════════════════════════════════════════════════════════════╝
        """);
    }
}
