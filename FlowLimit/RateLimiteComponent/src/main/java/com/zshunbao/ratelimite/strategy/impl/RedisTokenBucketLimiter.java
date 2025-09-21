package com.zshunbao.ratelimite.strategy.impl;

import com.zshunbao.ratelimite.annotation.RateLimiteStrategyName;
import com.zshunbao.ratelimite.common.RateLimiteConstants;
import com.zshunbao.ratelimite.strategy.IRateLimiterStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

/**
 * @program: FlowLimit
 * @ClassName RedisTokenBucketLimiter
 * @description: 基于redis实现的令牌桶限流算法
 * @author: zs宝
 * @create: 2025-09-20 20:09
 * @Version 1.0
 **/
@Component
@RateLimiteStrategyName(RateLimiteConstants.REDIS_TOKEN_BUCKET)
public class RedisTokenBucketLimiter implements IRateLimiterStrategy {
    private static final Logger logger = LoggerFactory.getLogger(RedisTokenBucketLimiter.class);
    private final RedisTemplate<String,Object>redisTemplate;
    private final DefaultRedisScript<Long> redisTokenBucketScript;
    public RedisTokenBucketLimiter(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.redisTokenBucketScript = new DefaultRedisScript<>();
    }

    @PostConstruct
    public void init(){
        logger.info("RedisTokenBucketLimiter 初始化加载lua脚本");
        redisTokenBucketScript.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/token_bucket.lua")));
        redisTokenBucketScript.setResultType(Long.class);
    }

    @Override
    public boolean tryAcquire(String key, int capacity, int period) {
        if(key==null || capacity<=0 || period<=0){
            logger.info("RedisTokenBucketLimiter 传入参数错误 key:{} capacity:{} permitsPerSecond:{}",key,capacity,period);
            return false;
        }
        //组装key
        String finalKey=RateLimiteConstants.REDIS_TOKEN_BUCKET_KEY+key;

        // 计算每秒生成的令牌数
        double tokensPerSecond = (double) capacity / period;
        List<String> finalKeys= Collections.singletonList(finalKey);
        Object[]args=new Object[]{
                //当前时间戳(毫秒)
                String.valueOf(System.currentTimeMillis()),
                //桶容量
                String.valueOf(capacity),
                //每秒生成的令牌数
                String.valueOf(tokensPerSecond),
                //本次请求需要的令牌数
                String.valueOf(1)
        };
        Long result=null;
        try {
            logger.info("RedisTokenBucketLimiter 执行脚本 key:{}",finalKey);
            result = redisTemplate.execute(redisTokenBucketScript,finalKeys,args);
            logger.info("RedisTokenBucketLimiter 执行脚本成功 key:{}",finalKey);
        }catch (Exception e){
            logger.info("RedisTokenBucketLimiter 执行脚本失败 key:{} 错误{}",finalKey,e.getMessage());
        }
        if(result==null|| result==0){
            logger.info("RedisTokenBucketLimiter 已经限流");
        }
        return result!=null && result==1;
    }
}
