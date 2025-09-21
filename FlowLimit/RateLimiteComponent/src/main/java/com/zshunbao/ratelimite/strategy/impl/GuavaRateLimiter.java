package com.zshunbao.ratelimite.strategy.impl;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.util.concurrent.RateLimiter;
import com.zshunbao.ratelimite.annotation.RateLimiteStrategyName;
import com.zshunbao.ratelimite.common.RateLimiteConstants;
import com.zshunbao.ratelimite.strategy.IRateLimiterStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * @program: FlowLimit
 * @ClassName GuavaRateLimiter
 * @description: Guvava本地限流
 * @author: zs宝
 * @create: 2025-09-19 21:40
 * @Version 1.0
 **/
@Component
@RateLimiteStrategyName(RateLimiteConstants.LOCAL_GUAVA)
public class GuavaRateLimiter implements IRateLimiterStrategy {
    private static final Logger logger = LoggerFactory.getLogger(GuavaRateLimiter.class);
    //使用 Guava Cache 存储不同 key 对应的 RateLimiter。
    //每个 RateLimiter 的生命周期为 1 分钟（写入后 1 分钟自动过期删除）
    public final Cache<String, RateLimiter> accessRecord= CacheBuilder.newBuilder()
            .expireAfterWrite(1, TimeUnit.MINUTES)
            .build();


    //limit 表示周期内允许的请求数。
    //period 表示时间周期（单位秒）。
    //(double) limit / period 计算出每秒允许产生的令牌数。
    @Override
    public boolean tryAcquire(String key, int limit, int period) {
        logger.info("GuavaRateLimiter 开始限流");
        RateLimiter rateLimiter = accessRecord.getIfPresent(key);
        //如果为空，则重新创建加入
        if(rateLimiter==null){
            logger.info("GuavaRateLimiter 对于对应key:{} 本地无记录",key);
            //基于 令牌桶算法，每秒生成 permitsPerSecond 个令牌。
            double permitsPerSecond = (double) limit / period;
            rateLimiter=RateLimiter.create(permitsPerSecond);
            accessRecord.put(key,rateLimiter);
        }
        // 尝试获取令牌
        return rateLimiter.tryAcquire();
    }
}
