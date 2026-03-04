package order.service;

import com.alibaba.fastjson2.JSON;
import com.example.entity.Orders;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import com.rabbitmq.client.Channel;

/**
 * 秒杀订单消息处理器 - 支持 ACK 确认机制
 */
@Service
public class SeckillOrderMessageHandler {

    @Resource
    private OrdersService ordersService;

    /**
     * 处理秒杀订单消息（带 ACK 确认）
     * @param message 消息内容
     * @param channel RabbitMQ channel
     * @param deliveryTag 消息标签
     */
    @RabbitListener(queues = "seckill.order.queue")
    public void handleMessage(String message, 
                             @Header(AmqpHeaders.CHANNEL) Channel channel,
                             @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            Orders orders = JSON.parseObject(message, Orders.class);
            
            System.out.println("收到秒杀订单消息：" + orders.getOrderId());
            
            // 实际的订单保存逻辑
            ordersService.seckillAdd(orders);
            
            // 手动 ACK
            channel.basicAck(deliveryTag, false);
            System.out.println("订单处理成功，已确认消息：" + orders.getOrderId());
            
        } catch (Exception e) {
            System.err.println("处理秒杀订单消息失败：" + e.getMessage());
            e.printStackTrace();
            
            try {
                // 失败时拒绝消息，不重新入队（避免死循环）
                channel.basicNack(deliveryTag, false, false);
                System.err.println("订单处理失败，消息已丢弃：" + deliveryTag);
                
                // TODO: 可以将失败的订单记录到数据库或发送到死信队列
                
            } catch (Exception ex) {
                System.err.println("ACK 确认失败：" + ex.getMessage());
            }
        }
    }
}
