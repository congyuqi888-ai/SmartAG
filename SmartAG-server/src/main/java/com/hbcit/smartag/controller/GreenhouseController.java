package com.hbcit.smartag.controller;

import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.GreenhouseService;
import com.hbcit.smartag.vo.GreenhouseVO;
import com.hbcit.smartag.vo.GrowthStageVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 大棚接口：对应前端 SmartAG.vue 顶部下拉框与 GrowthStageCard 生长阶段卡片 */
@RestController
@RequestMapping("/greenhouse")
public class GreenhouseController {

    @Autowired
    private GreenhouseService greenhouseService;

    @GetMapping("/all")
    public Result<List<GreenhouseVO>> all() {
        return greenhouseService.listAll();
    }

    @GetMapping("/growth_stage")
    public Result<GrowthStageVO> growthStage(@RequestParam Integer greenhouseId) {
        return greenhouseService.growthStage(greenhouseId);
    }
}
