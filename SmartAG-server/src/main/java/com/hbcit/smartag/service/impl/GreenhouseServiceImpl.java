package com.hbcit.smartag.service.impl;

import com.hbcit.smartag.entity.CropBatch;
import com.hbcit.smartag.entity.CropGrowthStage;
import com.hbcit.smartag.entity.Greenhouse;
import com.hbcit.smartag.mapper.CropBatchMapper;
import com.hbcit.smartag.mapper.CropGrowthStageMapper;
import com.hbcit.smartag.mapper.GreenhouseMapper;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.GreenhouseService;
import com.hbcit.smartag.vo.GreenhouseVO;
import com.hbcit.smartag.vo.GrowthStageVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class GreenhouseServiceImpl implements GreenhouseService {

    @Autowired
    private GreenhouseMapper greenhouseMapper;
    @Autowired
    private CropBatchMapper cropBatchMapper;
    @Autowired
    private CropGrowthStageMapper cropGrowthStageMapper;

    @Override
    public Result<List<GreenhouseVO>> listAll() {
        List<Greenhouse> list = greenhouseMapper.selectList(null);
        List<GreenhouseVO> voList = new ArrayList<>();
        for (Greenhouse g : list) {
            voList.add(GreenhouseVO.builder()
                    .greenhouseId(g.getGreenhouseId())
                    .greenhouseName(g.getName())   // 表里叫 name，前端要 greenhouseName
                    .cropId(g.getCropId())
                    .batchId(g.getBatchId())
                    .build());
        }
        return Result.success(voList);
    }

    @Override
    public Result<GrowthStageVO> growthStage(Integer greenhouseId) {
        CropBatch batch = cropBatchMapper.selectCurrentByGreenhouseId(greenhouseId);
        if (batch == null) {
            return Result.success(GrowthStageVO.builder()
                    .cropName("").currentStage("未种植").nextStage("--")
                    .daysToNext(0).hasCrop(false).build());
        }

        // 从种植日期到今天已经过了多少天
        long days = ChronoUnit.DAYS.between(batch.getPlantingDate().toLocalDate(), LocalDate.now());
        if (days < 0) days = 0;

        List<CropGrowthStage> stages = cropGrowthStageMapper.selectByCropId(batch.getCropId());
        if (stages.isEmpty()) {
            return Result.success(GrowthStageVO.builder()
                    .cropName(batch.getCropName()).currentStage("未配置生长阶段").nextStage("--")
                    .daysToNext(0).hasCrop(true).build());
        }

        // 按阶段时长累加，判断当前落在哪个区间
        String current = stages.get(stages.size() - 1).getStageName();
        String next = "已成熟";
        int daysToNext = 0;
        long acc = 0;
        for (int i = 0; i < stages.size(); i++) {
            CropGrowthStage s = stages.get(i);
            long end = acc + s.getDurationDays();
            if (days >= acc && days < end) {
                current = s.getStageName();
                if (i + 1 < stages.size()) {
                    next = stages.get(i + 1).getStageName();
                    daysToNext = (int) (end - days);
                } else {
                    next = "已成熟";
                    daysToNext = 0;
                }
                break;
            }
            acc = end;
        }

        return Result.success(GrowthStageVO.builder()
                .cropName(batch.getCropName())
                .currentStage(current)
                .nextStage(next)
                .daysToNext(daysToNext)
                .hasCrop(true)
                .build());
    }
}
