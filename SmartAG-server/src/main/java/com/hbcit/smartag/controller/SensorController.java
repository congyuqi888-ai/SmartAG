package com.hbcit.smartag.controller;

import com.hbcit.smartag.config.RabbitMQConfig;
import com.hbcit.smartag.dto.SensorDataInsertDto;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.SensorDataService;
import com.hbcit.smartag.vo.SensorHistoryVO;
import com.hbcit.smartag.vo.SensorLatestVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/sensor")
@Slf4j
public class SensorController {

    /** 数据库里的 sensor_type -> 前端契约的 key（前端写死 humidityAir / humiditySoil） */
    private static final Map<String, String> TYPE_TO_KEY = new LinkedHashMap<>();
    static {
        TYPE_TO_KEY.put("temperature", "temperature");
        TYPE_TO_KEY.put("light", "light");
        TYPE_TO_KEY.put("humidity_air", "humidityAir");
        TYPE_TO_KEY.put("humidity_soil", "humiditySoil");
        TYPE_TO_KEY.put("co2", "co2");
        TYPE_TO_KEY.put("oxygen", "oxygen");
    }

    @Autowired
    private SensorDataService sensorDataService;
    @Autowired
    private RabbitTemplate rabbitTemplate;

    // 模拟器上报入口：投递 MQ 即返回（异步解耦，不等落库）
    @PostMapping("/insert")
    public Result<Void> insert(@RequestBody SensorDataInsertDto dto) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.SENSOR_EXCHANGE,
                RabbitMQConfig.SENSOR_ROUTING_KEY,
                dto);
        return Result.success(null);
    }

    // 实时最新（Redis Hash 缓存）
    // 整合适配：数据库兜底路径返回的是 humidity_air 下划线命名，
    // 前端只认 humidityAir，这里统一转一次，避免卡片空值
    @GetMapping("/latest")
    public Result<SensorLatestVO> latest(@RequestParam Integer greenhouseId) {
        Result<SensorLatestVO> result = sensorDataService.getLatestData(greenhouseId);
        SensorLatestVO vo = result.getData();
        if (vo != null && vo.getItems() != null) {
            for (SensorLatestVO.SensorItemVO item : vo.getItems()) {
                String key = TYPE_TO_KEY.get(item.getSensorType());
                if (key != null) {
                    item.setSensorType(key);
                }
            }
        }
        return result;
    }

    // 15 天历史（Redis String 缓存）
    // 整合适配：Service 返回的是 {items:[{sensorType, daily:[{date, avgData}]}]}，
    // 前端 ECharts 要的是 {temperature:{dailyData:[{date, value}]}, ...} 的字典结构，
    // 因此在 Controller 这一层做一次形状转换，Service 与 VO 保持原样不动
    @GetMapping("/history/last15days")
    public Result<Map<String, Object>> history(@RequestParam Integer greenhouseId) {
        Result<SensorHistoryVO> result = sensorDataService.getHistory15Days(greenhouseId);

        Map<String, Object> charts = new LinkedHashMap<>();
        for (String key : TYPE_TO_KEY.values()) {
            Map<String, Object> series = new LinkedHashMap<>();
            series.put("dailyData", new ArrayList<Map<String, Object>>());
            charts.put(key, series);
        }

        SensorHistoryVO vo = result.getData();
        if (vo != null && vo.getItems() != null) {
            for (SensorHistoryVO.SensorHistoryItem item : vo.getItems()) {
                String key = TYPE_TO_KEY.get(item.getSensorType());
                if (key == null) continue;
                List<Map<String, Object>> dailyData = new ArrayList<>();
                if (item.getDaily() != null) {
                    for (SensorHistoryVO.DailyAvg d : item.getDaily()) {
                        Map<String, Object> point = new LinkedHashMap<>();
                        point.put("date", d.getDate());
                        point.put("value", d.getAvgData());
                        dailyData.add(point);
                    }
                }
                @SuppressWarnings("unchecked")
                Map<String, Object> series = (Map<String, Object>) charts.get(key);
                series.put("dailyData", dailyData);
            }
        }
        return Result.success(charts);
    }
}
