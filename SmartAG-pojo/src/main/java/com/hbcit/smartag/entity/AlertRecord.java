package com.hbcit.smartag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("alert_record")
public class AlertRecord {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer greenhouseId;
    private String sensorType;
    private Float alertValue;       // 告警时的值
    private Float thresholdValue;   // 触发的阈值
    private Integer alertLevel;     // 0 严重 1 警告
    private String alertMessage;
    private Integer status;         // 0 未处理 1 已处理
    private LocalDateTime createTime;
}
