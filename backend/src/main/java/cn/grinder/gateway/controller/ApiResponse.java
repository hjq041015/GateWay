package cn.grinder.gateway.controller;

import java.util.Map;

public record ApiResponse(int code, String message, Object data) {
    public static ApiResponse ok(String m, Object d) {
        return new ApiResponse(0, m, d == null ? Map.of() : d);
    }

    public static ApiResponse error(int c, String m, Object d) {
        return new ApiResponse(c, m, d);
    }
}
