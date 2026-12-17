package com.hbcit.smartag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hbcit.smartag.entity.SensorData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface SensorDataMapper extends BaseMapper<SensorData> {

    // 每种传感器取最新一条：子查询算最大时间，再 JOIN 回原表取整行
    @Select("SELECT sd.sensor_type, sd.data, sd.collection_time " +
            "FROM sensor_data sd " +
            "INNER JOIN (SELECT sensor_type, MAX(collection_time) AS max_time " +
            "FROM sensor_data WHERE greenhouse_id = #{greenhouseId} " +
            "GROUP BY sensor_type) latest " +
            "ON sd.sensor_type = latest.sensor_type AND sd.collection_time = latest.max_time " +
            "WHERE sd.greenhouse_id = #{greenhouseId}")
    List<Map<String, Object>> selectLatestByGreenhouseId(Integer greenhouseId);

    // 15 天日均值：按 传感器类型 + 日期 分组求平均
    @Select("SELECT sensor_type, DATE(collection_time) AS dt, AVG(data) AS avg_data " +
            "FROM sensor_data " +
            "WHERE greenhouse_id = #{greenhouseId} " +
            "AND collection_time >= DATE_SUB(CURDATE(), INTERVAL 15 DAY) " +
            "GROUP BY sensor_type, DATE(collection_time)")
    List<Map<String, Object>> selectHistory15Days(Integer greenhouseId);

    // ===== 溯源用：某个大棚自某个时间点起，六种传感器的总平均值 =====
    @Select("SELECT sensor_type, AVG(data) AS avg_data FROM sensor_data " +
            "WHERE greenhouse_id = #{greenhouseId} AND collection_time >= #{start} " +
            "GROUP BY sensor_type")
    List<Map<String, Object>> selectAvgSince(@Param("greenhouseId") Integer greenhouseId,
                                             @Param("start") LocalDateTime start);

    // ===== 溯源用：以种植日期为起点，每 7 天一个区间求周平均值 =====
    @Select("SELECT sensor_type, " +
            "       FLOOR(DATEDIFF(collection_time, #{start}) / 7) + 1 AS week_no, " +
            "       AVG(data) AS avg_data " +
            "FROM sensor_data " +
            "WHERE greenhouse_id = #{greenhouseId} AND collection_time >= #{start} " +
            "GROUP BY sensor_type, week_no ORDER BY week_no")
    List<Map<String, Object>> selectWeeklyAvgSince(@Param("greenhouseId") Integer greenhouseId,
                                                   @Param("start") LocalDateTime start);
}
