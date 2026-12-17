package com.hbcit.smartag.result;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分页返回结构：前端分页表格统一按 data.records / data.total 取值
 * （与 MyBatis-Plus 的 Page 对象字段名保持一致，前端无需改代码）
 */
@Data
public class PageResult<T> implements Serializable {

    private List<T> records;

    private long total;

    public static <T> PageResult<T> of(List<T> records, long total) {
        PageResult<T> r = new PageResult<>();
        r.setRecords(records);
        r.setTotal(total);
        return r;
    }
}
