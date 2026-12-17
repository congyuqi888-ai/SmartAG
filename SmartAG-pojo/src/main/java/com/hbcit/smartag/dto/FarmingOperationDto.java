package com.hbcit.smartag.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 农事新增 / 编辑 / 指派统一入参。
 * 前端三个按钮（新增、指派、完成任务）走的是同一个表单，
 * 靠 assignedUserId / deadline / taskId 是否为空来区分语义。
 */
@Data
public class FarmingOperationDto {

    /** 编辑时必传 */
    private Integer id;

    /** 完成任务时必传（等于记录 id） */
    private Integer taskId;

    private Integer greenhouseId;

    private String operationName;

    private String operationDetails;

    /** yyyy-MM-dd'T'HH:mm:ss 或 yyyy-MM-dd HH:mm:ss，JacksonConfig 已做容错 */
    private LocalDateTime operationTime;

    private String imageUrl;

    /** 指派给谁（为空表示不是指派） */
    private String assignedUserId;

    /** 任务截止时间 */
    private LocalDateTime deadline;
}
