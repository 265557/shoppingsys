package order.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.amqp.rabbit.listener.adapter.MessageListenerAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置类 - 用于秒杀订单异步处理
 */
@Configuration
@EnableRabbit
public class RabbitMQConfig {

    /**
     * 秒杀订单队列
     */
    @Bean
    public Queue seckillOrderQueue() {
        return new Queue("seckill.order.queue", true);
    }

    /**
     * 交换机
     */
    @Bean
    public TopicExchange seckillExchange() {
        return new TopicExchange("seckill.exchange");
    }

    /**
     * 绑定队列到交换机
     */
    @Bean
    public Binding seckillBinding(Queue seckillOrderQueue, TopicExchange seckillExchange) {
        return BindingBuilder.bind(seckillOrderQueue).to(seckillExchange).with("seckill.order.#");
    }

    /**
     * 订单消息监听器
     */
    @Bean
    public SimpleMessageListenerContainer seckillOrderContainer(
            org.springframework.amqp.rabbit.connection.ConnectionFactory connectionFactory,
            MessageListenerAdapter seckillOrderListenerAdapter) {
        SimpleMessageListenerContainer container = new SimpleMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.setQueueNames("seckill.order.queue");
        container.setMessageListener(seckillOrderListenerAdapter);
        container.setConcurrentConsumers(5); // 并发消费者数量
        container.setMaxConcurrentConsumers(10);
        return container;
    }

    @Bean
    public MessageListenerAdapter seckillOrderListenerAdapter(order.service.SeckillOrderMessageHandler handler) {
        return new MessageListenerAdapter(handler, "handleMessage");
    }
}
