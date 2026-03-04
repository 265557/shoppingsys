package sp.service;

import com.example.entity.Orders;
import com.example.mapper.OrdersMapper;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀订单服务 - 使用分布式锁和消息队列
 */
@Service
public class SeckillOrderService {

    private static final String ORDER_LOCK_KEY_PREFIX = "seckill:order:lock:";
    private static final String SECKILL_ORDER_QUEUE = "seckill.order.queue";

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private RabbitTemplate rabbitTemplate;

    @Resource
    private OrdersMapper ordersMapper;

    @Resource
    private GoodsSeckillService goodsSeckillService;

    /**
     * 使用分布式锁防止重复下单
     * @param userId 用户 ID
     * @param goodsId 商品 ID
     * @param count 购买数量
     * @return 是否成功获取锁
     */
    public boolean tryPlaceOrder(Integer userId, Integer goodsId, Integer count) {
        String lockKey = buildOrderLockKey(userId, goodsId);
        RLock lock = redissonClient.getLock(lockKey);

        // 尝试获取锁，最多等待 0 秒，锁持有时间 5 秒
        try {
            boolean isLocked = lock.tryLock(0, 5, TimeUnit.SECONDS);
            if (isLocked) {
                try {
                    // 检查是否已经下过单（限购逻辑）- 默认每人限购 1 件
                    boolean withinLimit = goodsSeckillService.checkUserOrderLimit(userId, goodsId, 1);
                    if (!withinLimit) {
                        return false; // 超出限购限制
                    }
                    return true;
                } finally {
                    lock.unlock();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        return false;
    }

    /**
     * 异步发送秒杀订单到消息队列
     * @param orders 订单信息
     */
    public void sendSeckillOrderToQueue(Orders orders) {
        rabbitTemplate.convertAndSend(SECKILL_ORDER_QUEUE, orders);
    }

    /**
     * 从消息队列消费订单并落库
     * @param orders 订单信息
     */
    public void consumeSeckillOrder(Orders orders) {
        try {
            // 确认库存是否扣减成功
            Long stockResult = goodsSeckillService.preDecrStock(orders.getGoodsId(), orders.getNum());
            if (stockResult != null && stockResult > 0) {
                // 库存扣减成功，保存订单到数据库
                ordersMapper.insert(orders);
                // 增加用户下单计数
                goodsSeckillService.incrUserOrderCount(orders.getUserId(), orders.getGoodsId());
                System.out.println("秒杀订单保存成功：" + orders.getOrderId());
            } else if (stockResult != null && stockResult == 0) {
                // 库存不足，进行补偿处理（可以发送通知等）
                System.err.println("商品库存不足，订单失败：" + orders.getOrderId());
                // TODO: 这里可以添加库存补偿逻辑，比如回滚之前的预减
            } else if (stockResult != null && stockResult < 0) {
                // Redis 中没有库存数据，需要从数据库同步
                System.err.println("Redis 中无库存数据，需要预热：" + orders.getGoodsId());
                // TODO: 触发库存预热
            }
        } catch (Exception e) {
            System.err.println("消费秒杀订单异常：" + e.getMessage());
            e.printStackTrace();
            // TODO: 可以将失败的订单重新放入队列或记录到死信队列
        }
    }

    /**
     * 构建订单锁的 key
     */
    private String buildOrderLockKey(Integer userId, Integer goodsId) {
        return ORDER_LOCK_KEY_PREFIX + userId + ":" + goodsId;
    }
}
