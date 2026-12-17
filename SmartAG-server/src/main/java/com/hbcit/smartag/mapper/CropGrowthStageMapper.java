package com.hbcit.smartag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hbcit.smartag.entity.CropGrowthStage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CropGrowthStageMapper extends BaseMapper<CropGrowthStage> {

    @Select("SELECT * FROM crop_growth_stages WHERE crop_id = #{cropId} ORDER BY stage_order")
    List<CropGrowthStage> selectByCropId(Integer cropId);
}
