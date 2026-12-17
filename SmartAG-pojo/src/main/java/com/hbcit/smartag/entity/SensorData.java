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
@TableName("sensor_data")
public class SensorData {
    @TableId(type = IdType.AUTO)
    private Integer id;             // 主键
    private Integer greenhouseId;   // 大棚ID
    private String sensorType;      // 传感器类型：temperature/humidity_air/...
    private Float data;             // 采集数值
    private LocalDateTime collectionTime; // 采集时间
}
