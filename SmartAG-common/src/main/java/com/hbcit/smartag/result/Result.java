package com.hbcit.smartag.result;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一返回结果类：所有接口统一返回 {code, msg, data} 结构，
 * 前端据此判断成功失败，无需为每个接口单独约定格式
 */
@Data
public class Result<T> implements Serializable {

    /** 1 成功，0 失败 */
    private Integer code;

    private String msg;

    private T data;

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.setCode(1);
        r.setMsg("操作成功");
        r.setData(data);
        return r;
    }

    public static <T> Result<T> error(String msg) {
        Result<T> r = new Result<>();
        r.setCode(0);
        r.setMsg(msg);
        return r;
    }
}
