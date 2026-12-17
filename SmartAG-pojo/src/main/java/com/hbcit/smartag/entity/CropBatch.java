package com.hbcit.smartag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 果蔬批次：一个大棚当前种着哪一批什么作物 */
@Data
@TableName("crop_batch")
public class CropBatch {

    @TableId(type = IdType.AUTO)
    private Integer batchId;

    private Integer cropId;

    private String cropName;

    private Integer greenhouseId;

    private LocalDateTime plantingDate;

    private LocalDateTime harvestDate;

    private LocalDateTime createTime;
}
