package com.hbcit.smartag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 果蔬生长阶段：按 stage_order 排列，duration_days 为持续天数 */
@Data
@TableName("crop_growth_stages")
public class CropGrowthStage {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer cropId;

    private Integer stageOrder;

    private String stageName;

    private Integer durationDays;
}
