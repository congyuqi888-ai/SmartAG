package com.hbcit.smartag.service;

import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.vo.GrowthStageVO;
import com.hbcit.smartag.vo.GreenhouseVO;

import java.util.List;

/** 大棚业务：列表 + 当前生长阶段推算 */
public interface GreenhouseService {

    /** 全部大棚（字段名已适配前端 greenhouseName） */
    Result<List<GreenhouseVO>> listAll();

    /** 某个大棚当前处于哪个生长阶段、离下一阶段还有几天 */
    Result<GrowthStageVO> growthStage(Integer greenhouseId);
}
