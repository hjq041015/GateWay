package cn.grinder.gateway.controller;

import cn.grinder.gateway.model.Task;
import cn.grinder.gateway.service.TaskService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/gateway/tasks/current")
public class TaskController {
    private final TaskService service;

    public TaskController(TaskService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse current() {
        Task task = service.current();
        if (task == null) return ApiResponse.ok("成功", null);
        Map<String, Object> data = new HashMap<>();
        data.put("taskId", task.getTaskId());
        data.put("orderNumber", task.getOrderNumber());
        data.put("sampleType", task.getSampleType());
        data.put("projects", task.getProjects());
        data.put("confirmed", task.isConfirmed());
        data.put("receivedAt", task.getReceivedAt());
        data.put("cups", task.isConfirmed() ? service.cups() : List.of());
        data.put("status", service.status());
        data.put("error", service.error());
        data.put("lastData", service.lastData());
        return ApiResponse.ok("成功", data);
    }

    @PutMapping("/projects")
    public ApiResponse projects(@RequestBody Map<String, Object> body) {
        List<Integer> ids = ((List<?>) body.get("projects")).stream().map(x -> ((Number) x).intValue()).toList();
        Task task = service.updateProjects(ids);
        return ApiResponse.ok("已保存", Map.of("projects", task.getProjects(), "cups", List.of()));
    }

    @PostMapping("/confirm")
    public ApiResponse confirm() {
        Task task = service.confirm();
        return ApiResponse.ok("订单已确认", Map.of("taskId", task.getTaskId()));
    }

    @PostMapping("/reset")
    public ApiResponse reset() {
        service.reset();
        return ApiResponse.ok("已重置", null);
    }
}



