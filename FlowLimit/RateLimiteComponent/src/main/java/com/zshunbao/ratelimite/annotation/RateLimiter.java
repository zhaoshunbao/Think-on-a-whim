package com.zshunbao.ratelimite.annotation;

import com.zshunbao.ratelimite.common.RateLimiteConstants;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

/**
 * @program: FlowLimit
 * @ClassName RateLimiter
 * @description: 自定义限流注解
 * @author: zs宝
 * @create: 2025-09-16 20:30
 * @Version 1.0
 **/
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Documented
public @interface RateLimiter {
    //根据什么东西限流
    String key() default "#ip";
    //限流策略
    String  strategy() default RateLimiteConstants.LOCAL_GUAVA;
    //如果是滑动窗口算法，就表示一个窗口内允许的最大请求数。
    //如果是令牌桶算法，就表示桶的大小
    int limit() default 10;
    //如果是滑动窗口算法，就表示滑动窗口大小
    //如果是令牌桶算法，就表示每秒生成的令牌数permitsPerSecond
    int period() default 10;

    // 限流触发时调用的兜底方法（可选：类内无参方法或同签名方法名）
    String fallbackMethod() default "fallbackMethod";


}
