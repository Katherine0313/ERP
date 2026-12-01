package com.erp.integration.ecommerce.service;

import com.erp.integration.ecommerce.config.EcommerceEventMqConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 电商订单事件消费者。ack 由容器管理：正常返回即 ack，
 * 技术异常按 spring.rabbitmq.listener.simple.retry 重试，耗尽后拒绝并进入死信队列。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "integration.ecommerce.event", name = "enabled", havingValue = "true")
public class EcommerceEventConsumer {

    private final EcommerceEventService eventService;

    public EcommerceEventConsumer(EcommerceEventService eventService) {
        this.eventService = eventService;
    }

    @RabbitListener(queues = EcommerceEventMqConfig.QUEUE)
    public void onEvent(String payload) {
        eventService.handleMessage(payload);
    }

    @RabbitListener(queues = EcommerceEventMqConfig.DLQ)
    public void onDeadLetter(String payload) {
        eventService.markDeadLetter(payload);
    }
}
