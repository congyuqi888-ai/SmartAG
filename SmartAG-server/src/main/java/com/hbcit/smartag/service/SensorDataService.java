package com.hbcit.smartag.service;

import com.hbcit.smartag.dto.SensorDataInsertDto;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.vo.SensorHistoryVO;
import com.hbcit.smartag.vo.SensorLatestVO;

public interface SensorDataService {

    /** 落库 + 双写实时缓存（供 RabbitMQ 消费者调用） */
    void saveAndCache(SensorDataInsertDto dto);

    /** 实时最新数据：缓存优先，未命中查 DB 兜底回写 */
    Result<SensorLatestVO> getLatestData(Integer greenhouseId);

    /** 15 天历史聚合：Cache-Aside 读时缓存，空值缓存 60 秒防穿透 */
    Result<SensorHistoryVO> getHistory15Days(Integer greenhouseId);
}
