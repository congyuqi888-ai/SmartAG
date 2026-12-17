package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 前端「15 天趋势图」返回：每种传感器一条日均值序列 */
@Data
public class SensorHistoryVO {
    private Integer greenhouseId;
    private List<SensorHistoryItem> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SensorHistoryItem {
        private String sensorType;
        private List<DailyAvg> daily; // 15 天日均值序列
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyAvg {
        private String date;   // yyyy-MM-dd
        private Double avgData;
    }
}
