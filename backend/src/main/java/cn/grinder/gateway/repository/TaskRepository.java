package cn.grinder.gateway.repository;

import cn.grinder.gateway.model.Task;

public interface TaskRepository {
    Task findCurrent();

    void save(Task task);

    void clear();
}


