package cn.grinder.gateway.model;
import java.time.LocalDateTime;
public record DeviceError(String code,String message,LocalDateTime updatedAt) {}
