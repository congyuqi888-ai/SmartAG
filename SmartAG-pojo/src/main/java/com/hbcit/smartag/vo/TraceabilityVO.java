package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 绿色溯源返回对象：一个批次的全生命周期视图。
 * 字段名严格对齐前端 Traceability.vue：
 * overallAverages[sensorKey] = 平均值，weeklyCharts[sensorKey] = [{week, value}]
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TraceabilityVO {

    private Integer batchId;

    private String cropName;

    /** 种植日期 yyyy-MM-dd HH:mm:ss */
    private String plantingDate;

    /** 收获日期，未收获为 null */
    private String harvestDate;

    /** 六种传感器的全周期平均值，key 为 temperature/humidityAir/... */
    private Map<String, Double> overallAverages;

    /** 六种传感器的周平均趋势 */
    private Map<String, List<WeekPoint>> weeklyCharts;

    /** 该批次的全部农事操作记录 */
    private List<FarmingRecordVO> farmingOperations;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WeekPoint {
        /** 第几周，如「第1周」 */
        private String week;
        private Double value;
    }
}
