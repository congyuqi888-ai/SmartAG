package com.hbcit.smartag.service.impl;

import com.hbcit.smartag.entity.CropBatch;
import com.hbcit.smartag.mapper.CropBatchMapper;
import com.hbcit.smartag.mapper.FarmingOperationMapper;
import com.hbcit.smartag.mapper.SensorDataMapper;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.TraceabilityService;
import com.hbcit.smartag.vo.FarmingRecordVO;
import com.hbcit.smartag.vo.TraceabilityVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TraceabilityServiceImpl implements TraceabilityService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 数据库里的 sensor_type -> 前端约定的 key */
    private static final Map<String, String> TYPE_TO_KEY = new LinkedHashMap<>();
    static {
        TYPE_TO_KEY.put("temperature", "temperature");
        TYPE_TO_KEY.put("light", "light");
        TYPE_TO_KEY.put("humidity_air", "humidityAir");
        TYPE_TO_KEY.put("humidity_soil", "humiditySoil");
        TYPE_TO_KEY.put("oxygen", "oxygen");
        TYPE_TO_KEY.put("co2", "co2");
    }

    @Autowired
    private CropBatchMapper cropBatchMapper;
    @Autowired
    private SensorDataMapper sensorDataMapper;
    @Autowired
    private FarmingOperationMapper farmingOperationMapper;

    @Override
    public Result<TraceabilityVO> trace(Integer batchId) {
        CropBatch batch = cropBatchMapper.selectById(batchId);
        if (batch == null) {
            return Result.error("未查询到该批次，请检查批次号");
        }

        LocalDateTime start = batch.getPlantingDate();
        LocalDateTime end = batch.getHarvestDate() == null ? LocalDateTime.now() : batch.getHarvestDate();

        // ① 全周期平均：六个 key 全部给前端占位，没数据的返回 null（前端显示 --）
        Map<String, Double> overall = new LinkedHashMap<>();
        TYPE_TO_KEY.values().forEach(k -> overall.put(k, null));
        for (Map<String, Object> row : sensorDataMapper.selectAvgSince(batch.getGreenhouseId(), start)) {
            String key = TYPE_TO_KEY.get(String.valueOf(row.get("sensor_type")));
            if (key == null) continue;
            Object avg = row.get("avg_data");
            overall.put(key, avg == null ? null : round(Double.parseDouble(avg.toString())));
        }

        // ② 周趋势：以种植日为第 1 天，每 7 天一个点
        Map<String, List<TraceabilityVO.WeekPoint>> weekly = new LinkedHashMap<>();
        TYPE_TO_KEY.values().forEach(k -> weekly.put(k, new ArrayList<>()));
        for (Map<String, Object> row : sensorDataMapper.selectWeeklyAvgSince(batch.getGreenhouseId(), start)) {
            String key = TYPE_TO_KEY.get(String.valueOf(row.get("sensor_type")));
            if (key == null) continue;
            Object weekNo = row.get("week_no");
            Object avg = row.get("avg_data");
            if (weekNo == null) continue;
            weekly.get(key).add(TraceabilityVO.WeekPoint.builder()
                    .week("第" + weekNo + "周")
                    .value(avg == null ? null : round(Double.parseDouble(avg.toString())))
                    .build());
        }

        // ③ 农事记录
        List<FarmingRecordVO> ops = farmingOperationMapper.selectByBatchId(batchId);
        ops.forEach(o -> o.setTaskId(o.getId()));

        TraceabilityVO vo = TraceabilityVO.builder()
                .batchId(batch.getBatchId())
                .cropName(batch.getCropName())
                .plantingDate(start.format(DT_FMT))
                .harvestDate(batch.getHarvestDate() == null ? null : end.format(DT_FMT))
                .overallAverages(overall)
                .weeklyCharts(weekly)
                .farmingOperations(ops)
                .build();
        return Result.success(vo);
    }

    private Double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
