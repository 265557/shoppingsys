package com.feign;

import com.example.entity.Account;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * @Description:
 */
@FeignClient(name = "tm-system",fallback =AccountFeignServiceFallback.class )
public interface AccountFeignService {
    @GetMapping("/user/account")
    public Account getAccount(@RequestParam(value = "token", defaultValue = "") String token);
}
