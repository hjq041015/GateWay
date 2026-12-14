package cn.grinder.gateway.controller;

import cn.grinder.gateway.model.Task;
import cn.grinder.gateway.service.TaskService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/order")
public class OrderController {
    private final TaskService service;

    public OrderController(TaskService service) {
        this.service = service;
    }

    @PostMapping
    public ApiResponse create(@RequestBody Map<String, Object> orderRequest) {
        String orderNumber = Objects.toString(
                orderRequest.containsKey("orderNumber") ? orderRequest.get("orderNumber") : orderRequest.get("taskId"), "").trim();
        Object sampleTypeValue = orderRequest.get("sampleType");
        int sampleType;
        try {
            sampleType = sampleTypeValue instanceof Number
                    ? ((Number) sampleTypeValue).intValue()
                    : Integer.parseInt(Objects.toString(sampleTypeValue, ""));
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sampleType 必须是数字 1 或 2");
        }
        Task task = service.create(orderNumber, sampleType);
        return ApiResponse.ok("接收成功", Map.of("taskId", task.getTaskId(), "orderNumber", task.getOrderNumber(), "sampleType", task.getSampleType()));
    }
}


