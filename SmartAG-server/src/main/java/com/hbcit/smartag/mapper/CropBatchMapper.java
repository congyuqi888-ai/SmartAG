package com.hbcit.smartag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hbcit.smartag.entity.CropBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CropBatchMapper extends BaseMapper<CropBatch> {

    /** 取大棚当前批次（未收获的优先，再按种植日期倒序） */
    @Select("SELECT * FROM crop_batch WHERE greenhouse_id = #{greenhouseId} " +
            "ORDER BY (harvest_date IS NULL) DESC, planting_date DESC LIMIT 1")
    CropBatch selectCurrentByGreenhouseId(Integer greenhouseId);

    @Select("SELECT * FROM crop_batch WHERE greenhouse_id = #{greenhouseId} ORDER BY planting_date DESC")
    List<CropBatch> selectListByGreenhouseId(Integer greenhouseId);
}
