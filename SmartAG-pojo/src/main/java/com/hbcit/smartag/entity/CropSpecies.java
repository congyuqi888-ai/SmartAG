package com.hbcit.smartag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 果蔬种类：名称 + 总生长天数 */
@Data
@TableName("crop_species")
public class CropSpecies {

    @TableId(type = IdType.AUTO)
    private Integer cropId;

    private String cropName;

    private Integer totalGrowthDays;

    private LocalDateTime createTime;
}
