package sp.service;

import com.example.entity.Goods;
import com.example.mapper.GoodsMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Service
public class GoodsSeckillService {

    private static final String STOCK_KEY_PREFIX = "seckill:stock:";
    private static final String HOT_GOODS_SET_KEY = "seckill:hot:goods";
    private static final String GOODS_CACHE_KEY_PREFIX = "goods:detail:";
    private static final String USER_ORDER_LIMIT_KEY_PREFIX = "seckill:user:order:limit:";

    private static final String DECR_STOCK_LUA =
            "local stock = tonumber(redis.call('get', KEYS[1])) " +
                    "if (not stock) then return -1 end " +
                    "if (stock <= 0) then return 0 end " +
                    "redis.call('decrby', KEYS[1], tonumber(ARGV[1])) " +
                    "return 1";

    @Resource
    private GoodsMapper goodsMapper;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    @Qualifier("decrStockRedisScript")
    private org.springframework.data.redis.core.script.RedisScript<Long> decrStockRedisScript;

    public void warmupStockToRedis() {
        List<Goods> goodsList = goodsMapper.selectAll(null);
        for (Goods goods : goodsList) {
            if (goods.getId() == null || goods.getCount() == null) {
                continue;
            }
            stringRedisTemplate.opsForValue().set(buildStockKey(goods.getId()), String.valueOf(goods.getCount()));
        }
    }

    public void warmupHotGoodsCache(List<Integer> goodsIds) {
        if (goodsIds == null || goodsIds.isEmpty()) {
            return;
        }
        for (Integer goodsId : goodsIds) {
            Goods goods = goodsMapper.selectById(goodsId);
            if (goods == null) {
                continue;
            }
            stringRedisTemplate.opsForValue().set(buildGoodsCacheKey(goodsId), com.alibaba.fastjson2.JSON.toJSONString(goods), Duration.ofMinutes(30));
            stringRedisTemplate.opsForSet().add(HOT_GOODS_SET_KEY, String.valueOf(goodsId));
        }
    }

    public boolean isHotGoods(Integer goodsId) {
        Boolean member = stringRedisTemplate.opsForSet().isMember(HOT_GOODS_SET_KEY, String.valueOf(goodsId));
        return Boolean.TRUE.equals(member);
    }

    public String getCachedGoodsJson(Integer goodsId) {
        return stringRedisTemplate.opsForValue().get(buildGoodsCacheKey(goodsId));
    }

    public void cacheGoodsDetail(Integer goodsId, Goods goods) {
        if (goods == null) {
            return;
        }
        stringRedisTemplate.opsForValue().set(buildGoodsCacheKey(goodsId), com.alibaba.fastjson2.JSON.toJSONString(goods), Duration.ofMinutes(30));
    }

    public Long preDecrStock(Integer goodsId, int count) {
        if (count <= 0) {
            return -1L;
        }
        return stringRedisTemplate.execute(decrStockRedisScript,
                Collections.singletonList(buildStockKey(goodsId)), String.valueOf(count));
    }

    public String buildStockKey(Integer goodsId) {
        return STOCK_KEY_PREFIX + goodsId;
    }

    public Set<String> allHotGoods() {
        Set<String> members = stringRedisTemplate.opsForSet().members(HOT_GOODS_SET_KEY);
        return members == null ? Collections.emptySet() : members;
    }

    public String buildGoodsCacheKey(Integer goodsId) {
        return GOODS_CACHE_KEY_PREFIX + goodsId;
    }

    /**
     * 检查用户下单是否超过限购限制
     * @param userId 用户 ID
     * @param goodsId 商品 ID
     * @param limit 限购数量
     * @return true-未超限，false-已超限
     */
    public boolean checkUserOrderLimit(Integer userId, Integer goodsId, Integer limit) {
        String key = USER_ORDER_LIMIT_KEY_PREFIX + userId + ":" + goodsId;
        String countStr = stringRedisTemplate.opsForValue().get(key);
        int currentCount = countStr == null ? 0 : Integer.parseInt(countStr);
        return currentCount < limit;
    }

    /**
     * 增加用户下单计数
     */
    public void incrUserOrderCount(Integer userId, Integer goodsId) {
        String key = USER_ORDER_LIMIT_KEY_PREFIX + userId + ":" + goodsId;
        stringRedisTemplate.opsForValue().increment(key);
        // 设置过期时间，比如秒杀活动结束后失效
        stringRedisTemplate.expire(key, java.time.Duration.ofHours(24));
    }
}

