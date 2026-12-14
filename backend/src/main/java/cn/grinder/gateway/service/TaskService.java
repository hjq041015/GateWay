package cn.grinder.gateway.service;

import cn.grinder.gateway.model.Cup;
import cn.grinder.gateway.model.DeviceError;
import cn.grinder.gateway.model.DeviceStatus;
import cn.grinder.gateway.model.Task;
import cn.grinder.gateway.repository.TaskRepository;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TaskService {
    private static final List<Integer> ORDER = List.of(1, 5, 9, 43, 44);
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DISPLAY_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final TaskRepository taskRepository;
    private final CodeGenerationService codeGenerationService;
    private final Map<Integer, List<Integer>> dailyProjectsBySampleType = new ConcurrentHashMap<>();
    private LocalDate projectConfigurationDate = LocalDate.now(BUSINESS_ZONE);
    private volatile DeviceStatus deviceStatus;
    private volatile DeviceError latestError;
    private volatile String lastDataTime;

    public TaskService(TaskRepository repository, CodeGenerationService codeService) {
        this.taskRepository = repository;
        this.codeGenerationService = codeService;
    }

    public Task current() {
        return taskRepository.findCurrent();
    }

    public List<Cup> cups() {
        Task task = require();
        return codeGenerationService.generate(task);
    }

    public Task create(String orderNumber, int sampleType) {
        resetProjectConfigurationIfNewDay();
        if (!orderNumber.matches("[\\w.-]{1,64}")) bad("单号不能为空，限64位字母、数字、下划线、点或短横线");
        if (sampleType != 1 && sampleType != 2) bad("样本类型必须为1或2");
        List<Integer> configuredProjects = dailyProjectsBySampleType.getOrDefault(sampleType, defaultProjects(sampleType));
        Task task = new Task(orderNumber, sampleType, configuredProjects);
        taskRepository.save(task);
        deviceStatus = null;
        latestError = null;
        lastDataTime = null;
        return task;
    }

    public Task updateProjects(@NonNull List<Integer> ids) {
        resetProjectConfigurationIfNewDay();
        Task task = require();
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(i -> !ORDER.contains(i)))
            bad("至少选择一个有效检测项目");
        List<Integer> sorted = ids.stream().distinct().sorted(Comparator.comparingInt(ORDER::indexOf)).toList();
        task.setProjects(sorted);
        dailyProjectsBySampleType.put(task.getSampleType(), new ArrayList<>(sorted));
        return task;
    }

    public Task confirm() {
        Task task = require();
        if (task.getProjects().isEmpty()) bad("至少选择一个检测项目");
        task.confirm();
        return task;
    }

    public void reset() {
        taskRepository.clear();
        deviceStatus = null;
        latestError = null;
        lastDataTime = null;
    }

    public Map<String, Object> data() {
        Task task = current();
        if (task == null) return Map.of("taskId", "", "cupCount", 0, "cups", List.of());
        if (!task.isConfirmed()) return Map.of("taskId", task.getTaskId(), "cupCount", 0, "cups", List.of());
        List<Cup> cupData = cups();
        lastDataTime = LocalDateTime.now(BUSINESS_ZONE).format(DISPLAY_TIME_FORMAT);
        return Map.of("taskId", task.getTaskId(), "cupCount", cupData.size(), "cups", cupData);
    }

    public void receiveStatus(String id, int value) {
        Task task = require();
        if (!task.getTaskId().equals(id) || value < 0 || value > 3) bad("未知任务或状态值无效");
        deviceStatus = new DeviceStatus(value, LocalDateTime.now());
        if (value == 2) task.finish();
    }

    public void receiveError(String code, String msg) {
        latestError = new DeviceError(code, msg, LocalDateTime.now());
    }

    public DeviceStatus status() {
        return deviceStatus;
    }

    public DeviceError error() {
        return latestError;
    }

    public String lastData() {
        return lastDataTime;
    }

    private Task require() {
        Task task = current();
        if (task == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "当前没有订单");
        return task;
    }

    private void bad(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private List<Integer> defaultProjects(int sampleType) {
        return sampleType == 1 ? List.of(1, 5, 9) : List.of(5, 9);
    }

    private synchronized void resetProjectConfigurationIfNewDay() {
        LocalDate currentDate = LocalDate.now(BUSINESS_ZONE);
        if (!projectConfigurationDate.equals(currentDate)) {
            dailyProjectsBySampleType.clear();
            projectConfigurationDate = currentDate;
        }
    }
}


