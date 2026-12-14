package cn.grinder.gateway.controller;

import cn.grinder.gateway.service.TaskService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Objects;
import java.util.List;

@RestController
@RequestMapping("/api")
public class DeviceController {
    private final TaskService service;

    public DeviceController(TaskService service) {
        this.service = service;
    }

    @GetMapping("/data")
    public ApiResponse data() {
        if (service.current() == null) return ApiResponse.error(1001, "当前没有订单", Map.of("taskId", "", "cupCount", 0, "cups", List.of()));
        if (!service.current().isConfirmed()) return ApiResponse.error(1002, "订单尚未确认", Map.of("taskId", service.current().getTaskId(), "cupCount", 0, "cups", List.of()));
        Map<String, Object> data = service.data();
        return ApiResponse.ok("获取成功", data);
    }

    @PostMapping("/status")
    public ApiResponse status(@RequestBody Map<String, Object> statusRequest) {
        String taskId = Objects.toString(statusRequest.get("taskId"), "");
        int status = ((Number) statusRequest.get("status")).intValue();
        service.receiveStatus(taskId, status);
        return ApiResponse.ok("状态已接收", null);
    }

    @PostMapping("/error")
    public ApiResponse error(@RequestBody Map<String, Object> errorRequest) {
        String errorCode = Objects.toString(errorRequest.get("code"), "");
        String errorMessage = Objects.toString(errorRequest.get("message"), "");
        service.receiveError(errorCode, errorMessage);
        return ApiResponse.ok("错误信息已接收", null);
    }
}



