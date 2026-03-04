package sp.service;

import com.example.entity.Goods;
import com.example.mapper.GoodsMapper;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * 库存补偿服务 - 处理数据一致性问题
 */
@Service
public class StockCompensateService {

    @Resource
    private GoodsMapper goodsMapper;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private GoodsSeckillService goodsSeckillService;

    /**
     * 当 Redis 扣减成功但订单保存失败时，回滚库存
     * @param goodsId 商品 ID
     * @param count 数量
     */
    public void rollbackStock(Integer goodsId, Integer count) {
        String stockKey = goodsSeckillService.buildStockKey(goodsId);
        stringRedisTemplate.opsForValue().increment(stockKey, count);
        System.out.println("回滚库存：商品 ID=" + goodsId + ", 数量=" + count);
    }

    /**
     * 从数据库同步库存到 Redis（用于 Redis 数据丢失的情况）
     * @param goodsId 商品 ID
     */
    public void syncStockFromDB(Integer goodsId) {
        RLock lock = redissonClient.getLock("sync:stock:" + goodsId);
        try {
            if (lock.tryLock(3, 10, TimeUnit.SECONDS)) {
                try {
                    // 双重检查
                    String currentStock = stringRedisTemplate.opsForValue().get(goodsSeckillService.buildStockKey(goodsId));
                    if (currentStock == null || "-1".equals(currentStock)) {
                        // Redis 中没有数据，从数据库加载
                        Goods goods = goodsMapper.selectById(goodsId);
                        if (goods != null) {
                            stringRedisTemplate.opsForValue().set(
                                goodsSeckillService.buildStockKey(goodsId),
                                String.valueOf(goods.getCount()),
                                Duration.ofHours(24)
                            );
                            System.out.println("从数据库同步库存：商品 ID=" + goodsId + ", 库存=" + goods.getCount());
                        }
                    }
                } finally {
                    lock.unlock();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 校验 Redis 和数据库库存是否一致
     * @param goodsId 商品 ID
     * @return true-一致，false-不一致
     */
    public boolean checkStockConsistency(Integer goodsId) {
        String redisStockStr = stringRedisTemplate.opsForValue().get(goodsSeckillService.buildStockKey(goodsId));
        if (redisStockStr == null) {
            return false;
        }

        int redisStock = Integer.parseInt(redisStockStr);
        Goods dbGoods = goodsMapper.selectById(goodsId);
        
        if (dbGoods == null) {
            return false;
        }

        // 允许一定的误差范围（因为可能有未同步的订单）
        int diff = Math.abs(dbGoods.getCount() - redisStock);
        boolean isConsistent = diff <= 5; // 误差范围 5 件
        
        if (!isConsistent) {
            System.err.println("库存不一致警告：商品 ID=" + goodsId + 
                ", Redis 库存=" + redisStock + 
                ", 数据库库存=" + dbGoods.getCount());
        }
        
        return isConsistent;
    }

    /**
     * 定时任务：定期同步库存数据
     */
    public void periodicSyncStock() {
        System.out.println("=== 开始定时同步库存 ===");
        // 获取所有热点商品
        var hotGoods = goodsSeckillService.allHotGoods();
        for (String goodsIdStr : hotGoods) {
            try {
                Integer goodsId = Integer.parseInt(goodsIdStr);
                syncStockFromDB(goodsId);
            } catch (Exception e) {
                System.err.println("同步库存失败：商品 ID=" + goodsIdStr);
            }
        }
        System.out.println("=== 库存同步完成 ===");
    }
}
