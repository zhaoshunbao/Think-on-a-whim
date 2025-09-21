package com.zshunbao.ratelimite.controller;

import com.zshunbao.ratelimite.annotation.RateLimiter;
import com.zshunbao.ratelimite.common.RateLimiteConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @program: FlowLimit
 * @ClassName RateLimiteController
 * @description:
 * @author: zs宝
 * @create: 2025-09-20 21:32
 * @Version 1.0
 **/
@RestController
@RequestMapping("/rateLimiter")
public class RateLimiteController {
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    // 使用Guava本地限流，60秒内最多5次请求
    @RateLimiter(strategy = RateLimiteConstants.LOCAL_GUAVA, limit = 5, period = 60, fallbackMethod = "fallbackMethod")
    @GetMapping("/guava")
    public String guavaTest() {
        return "Guava限流测试：请求成功";
    }

    // 使用Redis滑动窗口限流，60秒内最多5次请求
    @RateLimiter(strategy = RateLimiteConstants.REDIS_SLIDE_WINDOW, limit = 5, period = 60, fallbackMethod = "fallbackMethod")
    @GetMapping("/sliding")
    public String slidingWindowTest() {
        return "滑动窗口限流测试：请求成功";
    }

    // 使用Redis令牌桶限流，60秒内最多5次请求
    @RateLimiter(strategy = RateLimiteConstants.REDIS_TOKEN_BUCKET, limit = 5, period = 60, fallbackMethod = "fallbackMethod")
    @GetMapping("/token")
    public String tokenBucketTest() {
        return "令牌桶限流测试：请求成功";
    }

    // 使用Redission令牌桶限流，60秒内最多5次请求
    @RateLimiter(strategy = RateLimiteConstants.REDISSION, limit = 5, period = 60, fallbackMethod = "fallbackMethod")
    @GetMapping("/redission")
    public String redisssionTest() {
        return "redisssion限流测试：请求成功";
    }

    // 使用sentinel限流，
    @RateLimiter(strategy = RateLimiteConstants.SENTINEL, limit = 2, period = 2, fallbackMethod = "fallbackMethod")
    @GetMapping("/sentinel")
    public String sentinelTest() {
        return "sentinel限流测试：请求成功";
    }


    @GetMapping("/testRedis")
    public String testRedis() {
        redisTemplate.opsForValue().set("rateLimiter", "rateLimiter");
        return redisTemplate.opsForValue().get("rateLimiter");
    }

    public String fallbackMethod(){
        return "IP已被限流";
    }
}
