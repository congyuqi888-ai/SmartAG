package com.hbcit.smartag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 农事操作记录：既是「已完成的农事记录」，也是「指派中的任务」。
 * assigner_id 为空 = 自己新增的记录；不为空 = 上级指派给我的任务，
 * 任务完成的标志是 image_url（现场照片）被填上。
 */
@Data
@TableName("farming_operation")
public class FarmingOperation {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private Integer greenhouseId;

    private Integer cropId;

    private Integer batchId;

    private String operationName;

    private String operationDetails;

    private String imageUrl;

    private LocalDateTime operationTime;

    /** 执行人编号 */
    private String userId;

    /** 执行人姓名（冗余存储，列表免联表） */
    private String userName;

    /** 指派人编号，为空表示不是任务 */
    private String assignerId;

    /** 任务截止时间 */
    private LocalDateTime deadline;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
