package com.hbcit.smartag.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hbcit.smartag.entity.AlertRecord;
import com.hbcit.smartag.entity.Greenhouse;
import com.hbcit.smartag.mapper.AlertRecordMapper;
import com.hbcit.smartag.mapper.GreenhouseMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时阈值巡检：每 2 分钟遍历各大棚 Redis 实时数据，
 * 对比阈值三级判断 → 更新 status（驱动前端卡片变色）→ 超阈值写告警（带去重）。
 */
@Slf4j
@Component
public class SensorAlertTask {

    private static final String REALTIME_KEY_PREFIX = "smartag:sensor:realtime:";
    private static final int DEDUP_MINUTES = 5;

    // 阈值：{正常最小值, 正常最大值, 警告最小值, 警告最大值}
    private static final Map<String, float[]> THRESHOLDS = new LinkedHashMap<>();
    static {
        THRESHOLDS.put("temperature", new float[]{15f, 35f, 10f, 40f});
        THRESHOLDS.put("humidity_air", new float[]{40f, 80f, 30f, 90f});
        THRESHOLDS.put("humidity_soil", new float[]{40f, 80f, 30f, 90f}); // 手册未给，按空气湿度类比补充
        THRESHOLDS.put("light", new float[]{1000f, 50000f, 500f, 80000f});
        THRESHOLDS.put("co2", new float[]{300f, 1500f, 0f, 2000f});
        THRESHOLDS.put("oxygen", new float[]{18f, 21f, 15f, 25f});
    }

    private static final Map<String, String> TYPE_TO_FIELD = new LinkedHashMap<>();
    static {
        TYPE_TO_FIELD.put("temperature", "temperature");
        TYPE_TO_FIELD.put("humidity_air", "humidityAir");
        TYPE_TO_FIELD.put("humidity_soil", "humiditySoil");
        TYPE_TO_FIELD.put("light", "light");
        TYPE_TO_FIELD.put("co2", "co2");
        TYPE_TO_FIELD.put("oxygen", "oxygen");
    }

    private static final Map<String, String> TYPE_LABEL = new LinkedHashMap<>();
    static {
        TYPE_LABEL.put("temperature", "温度");
        TYPE_LABEL.put("humidity_air", "空气湿度");
        TYPE_LABEL.put("humidity_soil", "土壤湿度");
        TYPE_LABEL.put("light", "光照");
        TYPE_LABEL.put("co2", "CO2");
        TYPE_LABEL.put("oxygen", "氧气");
    }

    @Autowired
    private GreenhouseMapper greenhouseMapper;
    @Autowired
    private AlertRecordMapper alertRecordMapper;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Scheduled(cron = "0 */2 * * * ?")
    public void checkSensorAlerts() {
        log.info("开始传感器阈值巡检");
        List<Greenhouse> greenhouses = greenhouseMapper.selectList(
                new QueryWrapper<Greenhouse>().select("greenhouse_id"));
        for (Greenhouse gh : greenhouses) {
            checkGreenhouse(gh.getGreenhouseId());
        }
        log.info("传感器阈值巡检完成");
    }

    private void checkGreenhouse(Integer greenhouseId) {
        String key = REALTIME_KEY_PREFIX + greenhouseId;
        Map<Object, Object> sensorData = redisTemplate.opsForHash().entries(key);
        if (sensorData.isEmpty()) return;
        for (Map.Entry<String, float[]> entry : THRESHOLDS.entrySet()) {
            String field = TYPE_TO_FIELD.get(entry.getKey());
            Float value = extractValue(sensorData.get(field));
            if (value == null) continue;
            int status = evaluateStatus(value, entry.getValue());
            updateStatusInRedis(key, field, value, status); // 前端卡片联动
            if (status != 2) {
                createAlertIfNotDuplicate(greenhouseId, entry.getKey(), value, entry.getValue(), status);
            }
        }
    }

    // 三级状态：2 正常（绿） / 1 警告（黄） / 0 严重（红）
    private int evaluateStatus(float value, float[] t) {
        if (value >= t[0] && value <= t[1]) return 2;
        if (value >= t[2] && value <= t[3]) return 1;
        return 0;
    }

    // 更新 Redis 实时缓存的 status，但保留 data 与 collectionTime（否则前端卡片会变空）
    @SuppressWarnings("unchecked")
    private void updateStatusInRedis(String key, String field, Float value, int status) {
        Object raw = redisTemplate.opsForHash().get(key, field);
        Map<String, Object> item = (raw instanceof Map) ? (Map<String, Object>) raw : new LinkedHashMap<>();
        if (!item.containsKey("data")) item.put("data", value);
        if (!item.containsKey("collectionTime")) item.put("collectionTime", LocalDateTime.now().toString());
        item.put("status", status);
        redisTemplate.opsForHash().put(key, field, item);
    }

    private Float extractValue(Object raw) {
        if (!(raw instanceof Map)) return null;
        Object d = ((Map<?, ?>) raw).get("data");
        if (d == null) return null;
        return Float.parseFloat(d.toString());
    }

    // 5 分钟窗口去重：同大棚同类型已有未处理告警则跳过
    private void createAlertIfNotDuplicate(Integer greenhouseId, String sensorType,
                                           float value, float[] threshold, int status) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(DEDUP_MINUTES);
        AlertRecord existing = alertRecordMapper.findRecentUnresolved(greenhouseId, sensorType, since);
        if (existing != null) {
            log.debug("已有未处理告警，跳过重复写入");
            return;
        }
        float thresholdValue = (status == 0) ? threshold[3] : threshold[2];
        AlertRecord record = AlertRecord.builder()
                .greenhouseId(greenhouseId)
                .sensorType(sensorType)
                .alertValue(value)
                .thresholdValue(thresholdValue)
                .alertLevel(status == 0 ? 0 : 1)
                .alertMessage(String.format("%d 号棚%s%s：当前值%.1f，超出正常范围",
                        greenhouseId, TYPE_LABEL.get(sensorType),
                        status == 0 ? "严重" : "警告", value))
                .status(0)
                .createTime(LocalDateTime.now())
                .build();
        alertRecordMapper.insert(record);
        log.warn("告警:{}", record.getAlertMessage());
    }
}
