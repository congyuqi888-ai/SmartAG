package com.hbcit.smartag.mq;

import com.hbcit.smartag.config.RabbitMQConfig;
import com.hbcit.smartag.dto.SensorDataInsertDto;
import com.hbcit.smartag.service.SensorDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** 消息消费者：监听队列，写 MySQL + 更新 Redis 实时缓存（异步解耦） */
@Slf4j
@Component
public class SensorDataConsumer {

    @Autowired
    private SensorDataService sensorDataService;

    @RabbitListener(queues = RabbitMQConfig.SENSOR_QUEUE)
    public void onMessage(SensorDataInsertDto dto) {
        try {
            Thread.sleep(2000);          // ← 只加这 4 行，为了截图，截完删掉
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.info("收到传感器数据消息");
        sensorDataService.saveAndCache(dto);
    }
}
