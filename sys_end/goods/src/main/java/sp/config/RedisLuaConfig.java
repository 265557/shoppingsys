package sp.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

@Configuration
public class RedisLuaConfig {

    @Bean("decrStockRedisScript")
    public RedisScript<Long> decrStockRedisScript() {
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setResultType(Long.class);
        redisScript.setScriptText("local stock = tonumber(redis.call('get', KEYS[1])) " +
                "if (not stock) then return -1 end " +
                "if (stock <= 0) then return 0 end " +
                "redis.call('decrby', KEYS[1], tonumber(ARGV[1])) " +
                "return 1");
        return redisScript;
    }
}

