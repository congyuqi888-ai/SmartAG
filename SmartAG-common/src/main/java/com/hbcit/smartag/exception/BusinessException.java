package com.hbcit.smartag.exception;

/**
 * 自定义业务异常：由业务逻辑主动抛出（如「密码错误」），
 * 交给全局异常处理器统一转成友好提示
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String msg) {
        super(msg);
    }
}
