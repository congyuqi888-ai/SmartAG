package com.hbcit.smartag.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 模拟器上报的请求体（对应消息体，JSON 序列化走 RabbitMQ） */
@Data
public class SensorDataInsertDto {
    private Integer greenhouseId;
    private String sensorType;
    private Float data;
    private LocalDateTime collectionTime;
}
