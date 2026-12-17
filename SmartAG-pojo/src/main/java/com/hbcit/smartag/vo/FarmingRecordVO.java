package com.hbcit.smartag.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 农事记录 / 任务返回对象。
 * 一张表同时承载「农事记录」和「指派任务」两种语义，
 * 前端表格、我指派的任务、我的任务三个页面都用这一个结构。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FarmingRecordVO {

    private Integer id;

    private Integer greenhouseId;

    private String greenhouseName;

    private String cropName;

    private String operationName;

    private String operationDetails;

    private String imageUrl;

    /** 农事时间 yyyy-MM-dd HH:mm:ss */
    private String operationTime;

    /** 执行人编号 */
    private String userId;

    /** 执行人姓名 */
    private String userName;

    /** 指派人编号 */
    private String assignerId;

    /** 指派人姓名 */
    private String assignerName;

    /** 截止时间 yyyy-MM-dd HH:mm:ss */
    private String deadline;

    /** 任务编号（前端「去完成」回传用，等于记录 id） */
    private Integer taskId;
}
