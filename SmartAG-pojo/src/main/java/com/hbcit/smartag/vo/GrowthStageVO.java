package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 大棚当前生长阶段（首页「当前阶段 / 下一阶段」卡片）。
 * 字段名必须与前端 GrowthStageCard.vue 的 stageInfo 完全一致。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrowthStageVO {

    /** 作物名称，如「西红柿」 */
    private String cropName;

    /** 当前阶段名称 */
    private String currentStage;

    /** 下一阶段名称 */
    private String nextStage;

    /** 距离下一阶段还有几天 */
    private Integer daysToNext;

    /** 该大棚是否种植了作物 */
    private Boolean hasCrop;
}
