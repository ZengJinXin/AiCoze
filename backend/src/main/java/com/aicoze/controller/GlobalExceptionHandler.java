package com.aicoze.controller;

import com.aicoze.dto.ErrorBody;
import com.aicoze.exception.DingTalkDeliveryException;
import com.aicoze.exception.FeishuDeliveryException;
import com.aicoze.exception.LlmApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> badRequest(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .orElse("参数无效");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorBody(msg));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorBody> status(ResponseStatusException ex) {
        HttpStatus status = ex.getStatus();
        String reason = ex.getReason() == null ? status.getReasonPhrase() : ex.getReason();
        return ResponseEntity.status(status).body(new ErrorBody(reason));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorBody> illegalState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorBody(ex.getMessage()));
    }

    @ExceptionHandler(LlmApiException.class)
    public ResponseEntity<ErrorBody> llm(LlmApiException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ErrorBody(ex.getMessage()));
    }

    @ExceptionHandler(FeishuDeliveryException.class)
    public ResponseEntity<ErrorBody> feishu(FeishuDeliveryException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ErrorBody(ex.getMessage()));
    }

    @ExceptionHandler(DingTalkDeliveryException.class)
    public ResponseEntity<ErrorBody> dingTalk(DingTalkDeliveryException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ErrorBody(ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> fallback(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorBody("服务器内部错误"));
    }
}
