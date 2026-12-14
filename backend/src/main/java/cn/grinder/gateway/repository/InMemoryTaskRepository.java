package cn.grinder.gateway.repository;

import cn.grinder.gateway.model.Task;
import org.springframework.stereotype.Repository;

import java.util.concurrent.atomic.AtomicReference;

@Repository
public class InMemoryTaskRepository implements TaskRepository {
    private final AtomicReference<Task> current = new AtomicReference<>();

    public Task findCurrent() {
        return current.get();
    }

    public void save(Task task) {
        current.set(task);
    }

    public void clear() {
        current.set(null);
    }
}


