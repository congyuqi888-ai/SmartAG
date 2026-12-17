package com.hbcit.smartag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("greenhouse")
public class Greenhouse {
    @TableId(type = IdType.AUTO)
    private Integer greenhouseId;
    private String name;

    /** 整合扩展：当前种植的果蔬编号（对应 crop_species.crop_id） */
    private Integer cropId;

    /** 整合扩展：当前果蔬批次编号（对应 crop_batch.batch_id） */
    private Integer batchId;
}
