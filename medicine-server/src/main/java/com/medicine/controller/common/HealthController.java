package com.medicine.controller.common;

import com.medicine.common.result.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/common")
public class HealthController {

    @Value("${spring.application.name:medicine-server}")
    private String applicationName;

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("service", applicationName);
        data.put("status", "UP");
        data.put("javaVersion", System.getProperty("java.version"));
        return Result.success(data);
    }
}
