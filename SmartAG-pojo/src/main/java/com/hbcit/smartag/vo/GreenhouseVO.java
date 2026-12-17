package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 大棚列表返回对象。
 * 数据库里字段叫 greenhouse.name，前端契约要求 greenhouseName，
 * 所以这里用 VO 做一层「字段改名」，不去动已有表结构。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GreenhouseVO {

    private Integer greenhouseId;

    private String greenhouseName;

    private Integer cropId;

    private Integer batchId;
}
