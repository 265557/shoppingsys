package com.feign;

import com.example.entity.Account;

/**
 * @Description:
 */
public class AccountFeignServiceFallback implements AccountFeignService {
    @Override
    public Account getAccount(String token) {
        throw new RuntimeException("服务异常");
    }
}
