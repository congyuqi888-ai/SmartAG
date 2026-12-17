package com.hbcit.smartag.exception;

import com.hbcit.smartag.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器：@RestControllerAdvice 统一捕获三类异常，返回友好提示，绝不暴露堆栈
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常捕获（如「登录失败，用户名或密码错误」） */
    @ExceptionHandler(BusinessException.class)
    public Result<String> businessException(BusinessException e) {
        return Result.error(e.getMessage());
    }

    /** 参数校验异常捕获（@Valid 触发，取出 DTO 注解上的 message） */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<String> validException(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldError().getDefaultMessage();
        return Result.error(msg);
    }

    /** 系统未知异常兜底 */
    @ExceptionHandler(Exception.class)
    public Result<String> unknownException(Exception e) {
        log.error("系统异常", e);
        return Result.error("服务器内部异常，请联系管理员");
    }
}
