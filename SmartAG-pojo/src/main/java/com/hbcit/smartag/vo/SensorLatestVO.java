package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 前端「实时卡片」返回：一个大棚 6 种传感器最新值 */
@Data
public class SensorLatestVO {
    private Integer greenhouseId;
    private List<SensorItemVO> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SensorItemVO {
        private String sensorType;     // 传感器类型（= Hash field 名）
        private Float data;            // 当前值
        private Integer status;        // 2 正常 1 警告 0 严重（前端变色用）
        private String collectionTime; // 采集时间字符串
    }
}
