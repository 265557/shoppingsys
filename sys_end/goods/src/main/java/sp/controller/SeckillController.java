package sp.controller;

import com.example.common.Result;
import com.example.entity.Account;
import com.example.entity.Goods;
import com.example.entity.Orders;
import com.example.utils.CommonTokenUtil;
import com.feign.AccountFeignService;
import org.springframework.web.bind.annotation.*;
import sp.service.GoodsSeckillService;
import sp.service.SeckillOrderService;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 秒杀专用控制器
 */
@RestController
@RequestMapping("/seckill")
public class SeckillController {

    @Resource
    private GoodsSeckillService goodsSeckillService;

    @Resource
    private SeckillOrderService seckillOrderService;

    @Resource
    private AccountFeignService accountFeignService;

    /**
     * 秒杀下单接口 - 高并发场景
     * 1. 使用 Redis + Lua 原子扣减库存
     * 2. 使用分布式锁防止重复下单
     * 3. 使用 RabbitMQ 异步处理订单
     */
    @PostMapping("/order")
    public Result seckillOrder(@RequestParam Integer goodsId, 
                               @RequestParam(defaultValue = "1") Integer count) {
        // 获取当前用户
        Account currentUser = accountFeignService.getAccount(CommonTokenUtil.getToken());
        if (currentUser == null || currentUser.getId() == null) {
            return Result.error("请先登录");
        }

        // 1. 检查是否是热点商品
        boolean isHotGoods = goodsSeckillService.isHotGoods(goodsId);
        
        // 2. 使用分布式锁防止重复下单
        boolean locked = seckillOrderService.tryPlaceOrder(currentUser.getId(), goodsId, count);
        if (!locked) {
            return Result.error("操作过于频繁，请稍后再试");
        }

        // 3. Redis 预减库存
        Long stockResult = goodsSeckillService.preDecrStock(goodsId, count);
        if (stockResult == null || stockResult <= 0) {
            if (stockResult == null || stockResult < 0) {
                return Result.error("库存数据异常，请联系管理员");
            }
            return Result.error("库存不足");
        }

        // 4. 创建订单并发送到消息队列异步处理
        Orders orders = new Orders();
        orders.setUserId(currentUser.getId());
        orders.setGoodsId(goodsId);
        orders.setNum(count);
        orders.setOrderId(String.valueOf(System.currentTimeMillis()));
        
        // 获取商品信息设置价格
        Goods goods = goodsSeckillService.selectById(goodsId);
        if (goods != null) {
            orders.setPrice(goods.getPrice() * count);
            orders.setBusinessId(goods.getBusinessId());
        }

        // 5. 异步发送到 RabbitMQ
        seckillOrderService.sendSeckillOrderToQueue(orders);

        return Result.success("秒杀成功，订单处理中");
    }

    /**
     * 预热库存到 Redis
     */
    @PostMapping("/warmup/stock")
    public Result warmupStock() {
        goodsSeckillService.warmupStockToRedis();
        return Result.success("库存预热完成");
    }

    /**
     * 预热热点商品
     */
    @PostMapping("/warmup/hot-goods")
    public Result warmupHotGoods(@RequestBody java.util.List<Integer> goodsIds) {
        goodsSeckillService.warmupHotGoodsCache(goodsIds);
        return Result.success("热点商品预热完成");
    }

    /**
     * 查询热点商品列表
     */
    @GetMapping("/hot-goods")
    public Result getHotGoods() {
        return Result.success(goodsSeckillService.allHotGoods());
    }
}
