package com.hbcit.smartag.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hbcit.smartag.dto.SensorDataInsertDto;
import com.hbcit.smartag.entity.SensorData;
import com.hbcit.smartag.mapper.SensorDataMapper;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.SensorDataService;
import com.hbcit.smartag.vo.SensorHistoryVO;
import com.hbcit.smartag.vo.SensorLatestVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class SensorDataServiceImpl implements SensorDataService {

    private static final String REALTIME_KEY_PREFIX = "smartag:sensor:realtime:";
    private static final String HISTORY_KEY_PREFIX = "smartag:sensor:history:";
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // sensor_type(DB) -> Redis Hash field 名
    private static final Map<String, String> TYPE_TO_FIELD = new LinkedHashMap<>();
    static {
        TYPE_TO_FIELD.put("temperature", "temperature");
        TYPE_TO_FIELD.put("humidity_air", "humidityAir");
        TYPE_TO_FIELD.put("humidity_soil", "humiditySoil");
        TYPE_TO_FIELD.put("light", "light");
        TYPE_TO_FIELD.put("co2", "co2");
        TYPE_TO_FIELD.put("oxygen", "oxygen");
    }

    @Autowired
    private SensorDataMapper sensorDataMapper;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public void saveAndCache(SensorDataInsertDto dto) {
        SensorData entity = SensorData.builder()
                .greenhouseId(dto.getGreenhouseId())
                .sensorType(dto.getSensorType())
                .data(dto.getData())
                .collectionTime(dto.getCollectionTime())
                .build();
        sensorDataMapper.insert(entity);
        updateRealtimeCache(dto.getGreenhouseId(), dto.getSensorType(), dto.getData(), dto.getCollectionTime());
    }

    // ① 写入时双写缓存（Hash）：每次只更新对应 field，TTL 24 小时
    private void updateRealtimeCache(Integer greenhouseId, String sensorType, Float data, LocalDateTime time) {
        String field = TYPE_TO_FIELD.get(sensorType);
        if (field == null) return;
        // 模拟器若未传采集时间，用当前时间兜底，避免 NPE 导致消息消费失败
        LocalDateTime t = (time != null) ? time : LocalDateTime.now();
        String key = REALTIME_KEY_PREFIX + greenhouseId;
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("data", data);
        item.put("collectionTime", t.format(DT_FMT));
        item.put("status", 2); // 2=正常
        redisTemplate.opsForHash().put(key, field, item);
        redisTemplate.expire(key, 24, TimeUnit.HOURS);
    }

    // ② 读取：缓存命中直接返回；未命中查 DB 兜底并回写
    @Override
    public Result<SensorLatestVO> getLatestData(Integer greenhouseId) {
        String key = REALTIME_KEY_PREFIX + greenhouseId;
        Map<Object, Object> cached = redisTemplate.opsForHash().entries(key);
        if (!cached.isEmpty()) {
            return Result.success(buildLatestVO(greenhouseId, cached));
        }
        SensorLatestVO vo = loadLatestFromDB(greenhouseId);
        if (vo != null) writeRealtimeCache(greenhouseId, vo);
        return Result.success(vo);
    }

    private SensorLatestVO buildLatestVO(Integer greenhouseId, Map<Object, Object> cached) {
        SensorLatestVO vo = new SensorLatestVO();
        vo.setGreenhouseId(greenhouseId);
        List<SensorLatestVO.SensorItemVO> items = new ArrayList<>();
        for (Map.Entry<Object, Object> e : cached.entrySet()) {
            if (!(e.getValue() instanceof Map)) continue;
            @SuppressWarnings("unchecked")
            Map<String, Object> item = (Map<String, Object>) e.getValue();
            SensorLatestVO.SensorItemVO s = new SensorLatestVO.SensorItemVO();
            s.setSensorType(String.valueOf(e.getKey()));
            Object d = item.get("data");
            s.setData(d == null ? null : Float.parseFloat(d.toString()));
            Object st = item.get("status");
            s.setStatus(st == null ? 2 : Integer.parseInt(st.toString()));
            Object ct = item.get("collectionTime");
            s.setCollectionTime(ct == null ? null : ct.toString());
            items.add(s);
        }
        vo.setItems(items);
        return vo;
    }

    private SensorLatestVO loadLatestFromDB(Integer greenhouseId) {
        List<Map<String, Object>> rows = sensorDataMapper.selectLatestByGreenhouseId(greenhouseId);
        if (rows == null || rows.isEmpty()) return null;
        SensorLatestVO vo = new SensorLatestVO();
        vo.setGreenhouseId(greenhouseId);
        List<SensorLatestVO.SensorItemVO> items = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            SensorLatestVO.SensorItemVO s = new SensorLatestVO.SensorItemVO();
            s.setSensorType(String.valueOf(row.get("sensor_type")));
            Object d = row.get("data");
            s.setData(d == null ? null : Float.parseFloat(d.toString()));
            s.setStatus(2);
            Object ct = row.get("collection_time");
            s.setCollectionTime(ct == null ? null : ct.toString());
            items.add(s);
        }
        vo.setItems(items);
        return vo;
    }

    private void writeRealtimeCache(Integer greenhouseId, SensorLatestVO vo) {
        String key = REALTIME_KEY_PREFIX + greenhouseId;
        for (SensorLatestVO.SensorItemVO s : vo.getItems()) {
            String field = TYPE_TO_FIELD.get(s.getSensorType());
            if (field == null) continue;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("data", s.getData());
            item.put("collectionTime", s.getCollectionTime());
            item.put("status", s.getStatus());
            redisTemplate.opsForHash().put(key, field, item);
        }
        redisTemplate.expire(key, 24, TimeUnit.HOURS);
    }

    // ③ 15 天历史：Cache-Aside 读时缓存（TTL 10 分钟），空值缓存 60 秒防穿透
    @Override
    public Result<SensorHistoryVO> getHistory15Days(Integer greenhouseId) {
        String key = HISTORY_KEY_PREFIX + greenhouseId;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached instanceof SensorHistoryVO vo) {
            return Result.success(vo);
        }
        SensorHistoryVO vo = loadHistoryFromDB(greenhouseId);
        if (vo != null) {
            redisTemplate.opsForValue().set(key, vo, 10, TimeUnit.MINUTES);
        } else {
            redisTemplate.opsForValue().set(key, "", 60, TimeUnit.SECONDS);
        }
        return Result.success(vo);
    }

    private SensorHistoryVO loadHistoryFromDB(Integer greenhouseId) {
        List<Map<String, Object>> rows = sensorDataMapper.selectHistory15Days(greenhouseId);
        if (rows == null || rows.isEmpty()) return null;
        SensorHistoryVO vo = new SensorHistoryVO();
        vo.setGreenhouseId(greenhouseId);
        Map<String, List<SensorHistoryVO.DailyAvg>> byType = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String type = String.valueOf(row.get("sensor_type"));
            byType.computeIfAbsent(type, k -> new ArrayList<>());
            SensorHistoryVO.DailyAvg da = new SensorHistoryVO.DailyAvg();
            da.setDate(String.valueOf(row.get("dt")));
            Object avg = row.get("avg_data");
            da.setAvgData(avg == null ? null : Double.parseDouble(avg.toString()));
            byType.get(type).add(da);
        }
        List<SensorHistoryVO.SensorHistoryItem> items = new ArrayList<>();
        for (Map.Entry<String, List<SensorHistoryVO.DailyAvg>> e : byType.entrySet()) {
            items.add(SensorHistoryVO.SensorHistoryItem.builder()
                    .sensorType(e.getKey()).daily(e.getValue()).build());
        }
        vo.setItems(items);
        return vo;
    }
}
