package cn.grinder.gateway.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
public class ConfigController {
    private static final int[] PROJECT_IDS = {1, 5, 9, 43, 44};
    private static final String[] PROJECT_NAMES = {"黄曲霉毒素", "玉米赤霉烯酮毒素", "呕吐毒素", "重金属铅", "重金属镉"};

    @GetMapping("/gateway/config")
    public ApiResponse getConfig() {
        List<Map<String, Object>> projectDefinitions = new ArrayList<>();
        for (int projectIndex = 0; projectIndex < PROJECT_IDS.length; projectIndex++) {
            int projectId = PROJECT_IDS[projectIndex];
            projectDefinitions.add(Map.of(
                    "id", projectId,
                    "name", PROJECT_NAMES[projectIndex],
                    "group", projectId < 40 ? "toxin" : "heavyMetal"));
        }
        Map<String, Object> configuration = Map.of(
                "sampleTypes", Map.of("1", "玉米", "2", "小麦"),
                "projects", projectDefinitions,
                "defaultProjects", Map.of("1", List.of(1, 5, 9), "2", List.of(5, 9)),
                "weights", Map.of("toxin", 20, "heavyMetal", 11),
                "parallelCount", 1);
        return ApiResponse.ok("成功", configuration);
    }
}
