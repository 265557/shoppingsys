# 商城购物系统 - 使用指南与测试

## 一、环境准备

### 1.1 必需组件

启动以下服务：

```bash
# 1. MySQL 数据库
确保数据库正常运行，并创建相应表结构

# 2. Redis
redis-server --port 6379

# 3. RabbitMQ
# Windows: rabbitmq-server.bat
# Linux: rabbitmq-server

# 4. Nacos (服务注册中心)
cd nacos/bin
startup.cmd -m standalone  # Windows
./startup.sh -m standalone  # Linux
```

### 1.2 配置检查

**Redis 配置（application.properties）：**
```properties
spring.redis.host=127.0.0.1
spring.redis.port=6379
spring.redis.password=
```

**RabbitMQ 配置：**
```properties
spring.rabbitmq.host=127.0.0.1
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest
```

## 二、启动服务

### 2.1 启动顺序

```bash
# 1. 启动 Nacos
cd nacos/bin
startup.cmd -m standalone

# 2. 启动商品服务
cd sys_end/goods
mvn spring-boot:run

# 3. 启动订单服务
cd sys_end/order
mvn spring-boot:run

# 4. 启动网关
cd sys_end/gateway
mvn spring-boot:run
```

### 2.2 验证服务启动成功

访问 Nacos 控制台：http://localhost:8848/nacos

检查服务列表中是否包含：
- ✅ tm-goods
- ✅ tm-order
- ✅ tm-system

## 三、功能测试

### 3.1 库存预热测试

**目的：** 将商品库存加载到 Redis

```bash
curl -X POST http://localhost:8080/seckill/warmup/stock
```

**预期响应：**
```json
{
  "code": 200,
  "message": "库存预热完成",
  "data": null
}
```

**验证 Redis 数据：**
```bash
redis-cli
> keys seckill:stock:*
> get seckill:stock:1
```

### 3.2 热点商品预热测试

**目的：** 将热点商品信息缓存到 Redis

```bash
curl -X POST http://localhost:8080/seckill/warmup/hot-goods \
  -H "Content-Type: application/json" \
  -d '[1,2,3,4,5]'
```

**预期响应：**
```json
{
  "code": 200,
  "message": "热点商品预热完成",
  "data": null
}
```

**验证 Redis 缓存：**
```bash
redis-cli
> keys seckill:hot:goods
> SMEMBERS seckill:hot:goods
> get goods:detail:1
```

### 3.3 普通商品查询测试（二级缓存）

**第一次查询（从数据库加载）：**
```bash
curl http://localhost:8080/goods/selectById?id=1
```

**第二次查询（从 Caffeine 缓存）：**
```bash
curl http://localhost:8080/goods/selectById?id=1
```

**观察日志：**
- 第一次应该看到数据库查询日志
- 第二次应该直接返回，无数据库查询

### 3.4 秒杀下单测试（核心功能）

#### 场景 1：正常秒杀

```bash
curl -X POST "http://localhost:8080/seckill/order?goodsId=1&count=1" \
  -H "token: your-token-here"
```

**预期响应：**
```json
{
  "code": 200,
  "message": "秒杀成功，订单处理中",
  "data": null
}
```

**验证步骤：**
1. 检查 Redis 库存是否减少：
   ```bash
   redis-cli
   > get seckill:stock:1
   ```

2. 检查数据库订单表：
   ```sql
   SELECT * FROM orders ORDER BY id DESC LIMIT 1;
   ```

3. 检查用户限购计数：
   ```bash
   redis-cli
   > get seckill:user:order:limit:{userId}:1
   ```

#### 场景 2：重复下单测试

使用同一用户再次请求：
```bash
curl -X POST "http://localhost:8080/seckill/order?goodsId=1&count=1" \
  -H "token: your-token-here"
```

**预期响应（失败）：**
```json
{
  "code": 500,
  "message": "操作过于频繁，请稍后再试",
  "data": null
}
```

#### 场景 3：库存不足测试

当库存为 0 时请求：
```bash
curl -X POST "http://localhost:8080/seckill/order?goodsId=1&count=1"
```

**预期响应：**
```json
{
  "code": 500,
  "message": "库存不足",
  "data": null
}
```

### 3.5 高并发压力测试

使用 JMeter 或 Apache Bench 进行测试：

```bash
# 使用 ab 工具模拟 1000 个并发请求
ab -n 1000 -c 100 \
   -H "token: your-token-here" \
   -X POST \
   "http://localhost:8080/seckill/order?goodsId=1&count=1"
```

**观察指标：**
- ✅ 成功订单数量 = Redis 库存减少数量
- ✅ 无超卖现象
- ✅ 数据库订单数与 Redis 扣减一致
- ✅ 响应时间分布

## 四、监控与验证

### 4.1 Redis 监控

```bash
# 查看库存 key
redis-cli
> keys seckill:stock:*

# 查看热点商品
> SMEMBERS seckill:hot:goods

# 查看用户限购计数
> keys seckill:user:order:limit:*

# 查看分布式锁
> keys seckill:order:lock:*

# 实时监控命令
> monitor
```

### 4.2 RabbitMQ 监控

访问 RabbitMQ 管理界面：http://localhost:15672

用户名/密码：guest/guest

**检查项目：**
- Queues 中的 `seckill.order.queue`
- 消息生产速率和消费速率
- 是否有未确认的消息

### 4.3 数据库验证

```sql
-- 查看最新订单
SELECT * FROM orders ORDER BY id DESC LIMIT 10;

-- 统计今日订单数
SELECT COUNT(*) FROM orders 
WHERE DATE_FORMAT(create_time, '%Y-%m-%d') = CURDATE();

-- 验证库存一致性
SELECT g.id, g.name, g.count as db_count, 
       (SELECT COUNT(*) FROM orders o WHERE o.goods_id = g.id) as sold_count
FROM goods g
WHERE g.id IN (1, 2, 3);
```

### 4.4 日志分析

**关键日志：**
```
收到秒杀订单消息：20240304123456
秒杀订单保存成功：20240304123456
订单处理成功，已确认消息：20240304123456
```

**异常日志：**
```
商品库存不足，订单失败：20240304123456
Redis 中无库存数据，需要预热：1
处理秒杀订单消息失败：xxx
```

## 五、常见问题排查

### 问题 1：Redis 连接失败

**错误信息：**
```
io.lettuce.core.RedisConnectionException: Unable to connect to localhost:6379
```

**解决方案：**
```bash
# 检查 Redis 是否启动
ps aux | grep redis-server

# 启动 Redis
redis-server --port 6379

# 测试连接
redis-cli ping
```

### 问题 2：RabbitMQ 连接失败

**错误信息：**
```
org.springframework.amqp.AmqpConnectException
```

**解决方案：**
```bash
# 检查 RabbitMQ 状态
rabbitmqctl status

# 启动 RabbitMQ
rabbitmq-server

# 启用管理插件
rabbitmq-plugins enable rabbitmq_management
```

### 问题 3：库存数据不一致

**检查步骤：**
```bash
# 1. 查看 Redis 库存
redis-cli
> get seckill:stock:1

# 2. 查看数据库库存
mysql> select count from goods where id = 1;

# 3. 执行库存同步
curl -X POST http://localhost:8080/goods/seckill/syncStock/1
```

### 问题 4：消息队列积压

**原因：** 消费者处理速度慢于生产者

**解决方案：**
1. 增加消费者数量（修改 concurrentConsumers）
2. 优化订单保存逻辑
3. 开启多个订单服务实例

## 六、性能优化建议

### 6.1 Redis 优化

```properties
# 使用连接池
spring.redis.jedis.pool.max-active=100
spring.redis.jedis.pool.min-idle=10
spring.redis.jedis.pool.max-wait=3000

# 设置合理的过期时间
stringRedisTemplate.expire(key, Duration.ofHours(24))
```

### 6.2 RabbitMQ 优化

```properties
# 开启批量确认
spring.rabbitmq.listener.simple.acknowledge-mode=manual
spring.rabbitmq.listener.simple.prefetch=5

# 增加并发消费者
container.setConcurrentConsumers(10);
container.setMaxConcurrentConsumers(20);
```

### 6.3 数据库优化

```sql
-- 为订单表添加索引
CREATE INDEX idx_user_id ON orders(user_id);
CREATE INDEX idx_goods_id ON orders(goods_id);
CREATE INDEX idx_order_id ON orders(order_id);

-- 分表策略（按日期或用户 ID）
CREATE TABLE orders_202403 LIKE orders;
```

## 七、完整测试脚本

### 7.1 Bash 测试脚本

```bash
#!/bin/bash

BASE_URL="http://localhost:8080"

echo "=== 1. 库存预热 ==="
curl -X POST $BASE_URL/seckill/warmup/stock

echo -e "\n\n=== 2. 热点商品预热 ==="
curl -X POST -H "Content-Type: application/json" \
     -d '[1,2,3]' \
     $BASE_URL/seckill/warmup/hot-goods

echo -e "\n\n=== 3. 查询热点商品 ==="
curl $BASE_URL/seckill/hot-goods

echo -e "\n\n=== 4. 秒杀下单 ==="
for i in {1..5}; do
  echo "第 $i 次下单..."
  curl -X POST "$BASE_URL/seckill/order?goodsId=1&count=1" \
       -H "token: test-token"
  echo ""
  sleep 1
done

echo -e "\n\n=== 5. 验证 Redis 库存 ==="
redis-cli get seckill:stock:1
```

### 7.2 Postman 集合

导入以下 JSON 到 Postman：

```json
{
  "info": {
    "name": "商城秒杀测试"
  },
  "item": [
    {
      "name": "库存预热",
      "request": {
        "method": "POST",
        "url": "http://localhost:8080/seckill/warmup/stock"
      }
    },
    {
      "name": "秒杀下单",
      "request": {
        "method": "POST",
        "url": "http://localhost:8080/seckill/order?goodsId=1&count=1",
        "header": [
          {
            "key": "token",
            "value": "your-token"
          }
        ]
      }
    }
  ]
}
```

## 八、下一步扩展

1. **集成 Sentinel 限流**
   - 接口级别限流
   - 用户级别限流

2. **监控告警**
   - Prometheus + Grafana
   - 库存预警
   - 订单量异常检测

3. **分布式事务**
   - Seata 保证最终一致性
   - TCC 模式

4. **弹性伸缩**
   - Kubernetes HPA
   - 根据 CPU/内存自动扩缩容
