package com.campusfood.admin.common.exception;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** 全局异常处理器（保持原有管理端错误响应结构不变）。 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> requestError(ResponseStatusException exception) {
        var status = exception.getStatusCode();
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(),
                "message", exception.getReason() == null ? "请求失败" : exception.getReason()));
    }
}
