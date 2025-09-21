package com.zshunbao.ratelimite.strategy.impl;

import com.zshunbao.ratelimite.annotation.RateLimiteStrategyName;
import com.zshunbao.ratelimite.common.RateLimiteConstants;
import com.zshunbao.ratelimite.strategy.IRateLimiterStrategy;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * @program: FlowLimit
 * @ClassName RedissionRateLimiter
 * @description: 利用Redission实现限流
 * @author: zs宝
 * @create: 2025-09-21 10:24
 * @Version 1.0
 **/
@Component
@RateLimiteStrategyName(RateLimiteConstants.REDISSION)
public class RedissionRateLimiter implements IRateLimiterStrategy {
    private static final Logger logger = LoggerFactory.getLogger(RedissionRateLimiter.class);

    private final RedissonClient redisson;

    public RedissionRateLimiter(RedissonClient redisson) {
        this.redisson = redisson;
    }

    @Override
    public boolean tryAcquire(String key, int limit, int period) {
        String finalKey=RateLimiteConstants.REDISSION_KEY+key;
        //获得ratelimiter,RRateLimiter 是基于 令牌桶算法 实现的分布式限流器。
        RRateLimiter rateLimiter = redisson.getRateLimiter(finalKey);
        //初始化限流规则（仅首次生效，已存在则返回false）
        rateLimiter.trySetRate(
                // 所有实例共享
                RateType.OVERALL,
                // 周期内最大请求数
                limit,
                // 周期长度
                period,
                RateIntervalUnit.SECONDS
        );
        boolean allowed=false;
        try {
            logger.info("RedissionRateLimiter 执行限流 key:{}",finalKey);
            allowed = rateLimiter.tryAcquire();
            logger.info("RedissionRateLimiter 执行限流成功 key:{}",finalKey);
        } catch (Exception e) {
            logger.info("RedissionRateLimiter 执行限流失败 key:{} 错误:{}",finalKey,e.getMessage());
        }
        return allowed;
    }
}
