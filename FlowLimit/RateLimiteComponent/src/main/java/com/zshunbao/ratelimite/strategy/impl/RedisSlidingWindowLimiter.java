package com.zshunbao.ratelimite.strategy.impl;

import com.zshunbao.ratelimite.annotation.RateLimiteStrategyName;
import com.zshunbao.ratelimite.common.RateLimiteConstants;
import com.zshunbao.ratelimite.strategy.IRateLimiterStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Collections;
import java.util.List;

/**
 * @program: FlowLimit
 * @ClassName RedisSlidingWindowLimiter
 * @description: 基于redis实现的滑动窗口限流算法
 * @author: zs宝
 * @create: 2025-09-20 19:43
 * @Version 1.0
 **/
@Component
@RateLimiteStrategyName(RateLimiteConstants.REDIS_SLIDE_WINDOW)
public class RedisSlidingWindowLimiter implements IRateLimiterStrategy {
    private static final Logger logger = LoggerFactory.getLogger(RedisSlidingWindowLimiter.class);
    private final RedisTemplate<String,Object>redisTemplate;
    //对应的Lua脚本
    private final DefaultRedisScript<Long> slidingWindowScript;

    public RedisSlidingWindowLimiter(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.slidingWindowScript = new DefaultRedisScript<>();;
    }

    //@PostConstruct：Spring 生命周期注解，Bean 初始化后执行。
    @PostConstruct
    public void init(){
        logger.info("RedisSlidingWindowLimiter 初始化加载lua脚本");
        //加载lua脚本
        slidingWindowScript.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/sliding_window.lua")));
        slidingWindowScript.setResultType(Long.class);
    }


    @Override
    public boolean tryAcquire(String key, int limit, int window) {
        String finalKey=RateLimiteConstants.REDIS_SLIDING_WINDOW_KEY +key;
        //时间转为ms
        long windowSize=window*1000L;
        long currentTime = System.currentTimeMillis();
        //构建一个只包含单个元素的不可变 List
        List<String>finalKeys= Collections.singletonList(finalKey);
        //以字符串传递参数
        Object[]args=new Object[]{
               String.valueOf(windowSize),
               String.valueOf(limit),
               String.valueOf(currentTime)
        };
        logger.info("RedisSlidingWindowLimiter 开始限流 key:{}",finalKey);
        //执行脚本
        //作为 Redis 脚本执行时的 KEYS 参数。
        //在调用 redisTemplate.execute(slidingWindowScript, keys, args); 时，
        //keys 对应 Lua 脚本里的 KEYS 数组。
        //args 对应 Lua 脚本里的 ARGV 数组。

        Long result= null;
        try {
            logger.info("RedisSlidingWindowLimiter 执行脚本 key:{}",finalKey);
            result = redisTemplate.execute(slidingWindowScript,finalKeys,args);
            logger.info("RedisSlidingWindowLimiter 执行脚本成功 key:{}",finalKey);
        } catch (Exception e) {
            logger.info("RedisSlidingWindowLimiter 执行脚本失败 key:{} 错误{}",finalKey,e.getMessage());
        }
        if(result==null|| result==0){
            logger.info("RedisSlidingWindowLimiter 已经限流");
        }
        return result!=null && result==1;
    }
}
