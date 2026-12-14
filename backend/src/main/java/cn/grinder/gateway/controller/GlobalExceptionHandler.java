package cn.grinder.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ApiResponse handleResponseStatusException(ResponseStatusException exception) {
        int businessCode = exception.getStatusCode().equals(HttpStatus.CONFLICT) ? 4090 : 4000;
        return ApiResponse.error(businessCode, exception.getReason() == null ? "请求参数无效" : exception.getReason(), null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResponse handleUnreadableRequest(HttpMessageNotReadableException exception) {
        return ApiResponse.error(4001, "请求 JSON 格式错误，sampleType 必须是数字 1 或 2", null);
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse handleUnexpectedException(Exception exception) {
        return ApiResponse.error(5000, "服务器处理请求失败", null);
    }
}
