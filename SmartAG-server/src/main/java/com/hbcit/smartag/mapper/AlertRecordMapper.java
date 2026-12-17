package com.hbcit.smartag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hbcit.smartag.entity.AlertRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AlertRecordMapper extends BaseMapper<AlertRecord> {

    // 防重复告警：查最近 N 分钟内同大棚同类型是否有未处理告警
    @Select("SELECT * FROM alert_record " +
            "WHERE greenhouse_id = #{greenhouseId} AND sensor_type = #{sensorType} " +
            "AND status = 0 AND create_time >= #{since} " +
            "ORDER BY create_time DESC LIMIT 1")
    AlertRecord findRecentUnresolved(@Param("greenhouseId") Integer greenhouseId,
                                     @Param("sensorType") String sensorType,
                                     @Param("since") LocalDateTime since);

    @Select("SELECT * FROM alert_record ORDER BY create_time DESC LIMIT #{limit}")
    List<AlertRecord> findLatest(@Param("limit") Integer limit);
}
