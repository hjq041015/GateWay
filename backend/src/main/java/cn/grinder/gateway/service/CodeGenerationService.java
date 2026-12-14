package cn.grinder.gateway.service;

import cn.grinder.gateway.model.Cup;
import cn.grinder.gateway.model.Task;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.StringJoiner;

@Service
public class CodeGenerationService {
    private static final List<Integer> ORDER = List.of(1, 5, 9, 43, 44);

    public List<Cup> generate(Task task) {
        List<Cup> result = new ArrayList<>();
        addCup(result, task, true, 20);
        addCup(result, task, false, 11);
        return result;
    }

    private void addCup(List<Cup> cups, Task task, boolean toxin, int weight) {
        List<Integer> projectIds = task.getProjects().stream().filter(projectId -> (projectId < 40) == toxin).sorted(Comparator.comparingInt(ORDER::indexOf)).toList();
        if (projectIds.isEmpty()) return;
        StringJoiner j = new StringJoiner("&");
        for (int projectId : projectIds) j.add(projectId + "^" + curve(task.getSampleType(), projectId) + "^1");
        cups.add(new Cup(j + "|" + task.getSampleType() + "|" + task.getOrderNumber() + "|1|1|1|" + weight, weight));
    }

    private int curve(int type, int id) {
        if (type == 1) return id < 40 ? 0 : 1;
        return id == 1 ? 3 : (id < 40 ? 1 : 2);
    }
}


