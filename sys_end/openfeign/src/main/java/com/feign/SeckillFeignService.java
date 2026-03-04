package com.feign;

import com.example.entity.Goods;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(value = "tm-goods")
public interface SeckillFeignService {

    @PostMapping("/goods/seckill/preDecrStock")
    Long preDecrStock(@RequestParam("goodsId") Integer goodsId, @RequestParam("count") Integer count);

    @GetMapping("/goods/selectById")
    Goods selectById(@RequestParam("id") Integer id);
}

