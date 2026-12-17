package com.hbcit.smartag.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 消息路由声明：交换机 + 队列 + 绑定 + JSON 序列化。
 * 生产者发到交换机（携带路由键），交换机按路由键精确转发到队列。
 */
@Configuration
public class RabbitMQConfig {
    public static final String SENSOR_QUEUE = "smartag.sensor.data";
    public static final String SENSOR_EXCHANGE = "smartag.sensor.exchange";
    public static final String SENSOR_ROUTING_KEY = "sensor.data.insert";

    @Bean
    public Queue sensorQueue() {
        return QueueBuilder.durable(SENSOR_QUEUE).build(); // 队列持久化
    }

    @Bean
    public DirectExchange sensorExchange() {
        return new DirectExchange(SENSOR_EXCHANGE); // 精确匹配交换机
    }

    @Bean
    public Binding sensorBinding(Queue sensorQueue, DirectExchange sensorExchange) {
        return BindingBuilder.bind(sensorQueue)
                .to(sensorExchange).with(SENSOR_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter(); // 消息体以 JSON 存储
    }
}
