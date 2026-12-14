package cn.grinder.gateway.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Task {
    private final String taskId;
    private final String orderNumber;
    private final int sampleType;
    private final LocalDateTime receivedAt;
    private List<Integer> projects;
    private boolean confirmed;
    private boolean finished;

    public Task(String orderNumber, int sampleType, List<Integer> projects) {
        this.taskId = UUID.randomUUID().toString();
        this.orderNumber = orderNumber;
        this.sampleType = sampleType;
        this.projects = new ArrayList<>(projects);
        this.receivedAt = LocalDateTime.now();
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public String getTaskId() {
        return taskId;
    }

    public int getSampleType() {
        return sampleType;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public List<Integer> getProjects() {
        return projects;
    }

    public void setProjects(List<Integer> p) {
        projects = new ArrayList<>(p);
        confirmed = false;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public void confirm() {
        confirmed = true;
    }

    public boolean isFinished() {
        return finished;
    }

    public void finish() {
        finished = true;
    }
}


