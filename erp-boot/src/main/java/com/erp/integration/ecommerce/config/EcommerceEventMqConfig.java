package com.erp.integration.ecommerce.config;

import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 电商订单事件队列拓扑，与电商侧发布器使用同一组名称（声明幂等）。
 * 仅在事件开关打开时声明，关闭时 ERP 不连接 RabbitMQ。
 *
 * Bean 命名遵循 Spring AMQP 默认约定：connectionFactory / rabbitAdmin /
 * rabbitListenerContainerFactory，与 starter-amqp 的自动配置命名对齐，
 * 避免按类型注入时因未来新增 ConnectionFactory 而产生歧义。
 */
@Configuration
@EnableRabbit
@ConditionalOnProperty(prefix = "integration.ecommerce.event", name = "enabled", havingValue = "true")
public class EcommerceEventMqConfig {

    public static final String EXCHANGE = "erp.integration.order";
    public static final String QUEUE = "erp.integration.order.q";
    public static final String DLX = "erp.integration.order.dlx";
    public static final String DLQ = "erp.integration.order.dlq";
    public static final String ROUTING_KEY = "order.event";

    @Bean
    public CachingConnectionFactory connectionFactory(
            @Value("${spring.rabbitmq.host:127.0.0.1}") String host,
            @Value("${spring.rabbitmq.port:5672}") int port,
            @Value("${spring.rabbitmq.username:guest}") String username,
            @Value("${spring.rabbitmq.password:guest}") String password,
            @Value("${spring.rabbitmq.virtual-host:/erp}") String virtualHost) {
        CachingConnectionFactory connectionFactory = new CachingConnectionFactory(host, port);
        connectionFactory.setUsername(username);
        connectionFactory.setPassword(password);
        connectionFactory.setVirtualHost(virtualHost);
        return connectionFactory;
    }

    @Bean
    public RabbitAdmin rabbitAdmin(CachingConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            CachingConnectionFactory connectionFactory,
            @Value("${spring.rabbitmq.listener.simple.prefetch:10}") int prefetch,
            @Value("${spring.rabbitmq.listener.simple.retry.max-attempts:3}") int maxAttempts,
            @Value("${spring.rabbitmq.listener.simple.retry.initial-interval:2000}") long initialInterval,
            @Value("${spring.rabbitmq.listener.simple.retry.multiplier:2}") double multiplier,
            @Value("${spring.rabbitmq.listener.simple.retry.max-interval:10000}") long maxInterval) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setAcknowledgeMode(AcknowledgeMode.AUTO);
        factory.setPrefetchCount(prefetch);
        factory.setDefaultRequeueRejected(false);
        factory.setAdviceChain(RetryInterceptorBuilder.stateless()
                .maxRetries(Math.max(maxAttempts - 1, 0))
                .backOffOptions(initialInterval, multiplier, maxInterval)
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build());
        return factory;
    }

    @Bean
    public Declarables ecommerceEventDeclarables() {
        TopicExchange exchange = new TopicExchange(EXCHANGE, true, false);
        DirectExchange dlx = new DirectExchange(DLX, true, false);
        Queue queue = QueueBuilder.durable(QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(ROUTING_KEY)
                .build();
        Queue dlq = QueueBuilder.durable(DLQ).build();
        Binding binding = BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
        Binding dlqBinding = BindingBuilder.bind(dlq).to(dlx).with(ROUTING_KEY);
        return new Declarables(List.of(exchange, dlx, queue, dlq, binding, dlqBinding));
    }
}
