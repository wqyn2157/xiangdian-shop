package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@Tag(name = "13. 系统健康检查", description = "服务连通性与状态探测")
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    @Operation(summary = "服务健康检查")
    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of(
                "service", "xiangdian-shop-backend",
                "status", "UP",
                "timestamp", LocalDateTime.now().toString()
        ));
    }
}
