package com.zshunbao.ratelimite.factory;

import com.zshunbao.ratelimite.annotation.RateLimiteStrategyName;
import com.zshunbao.ratelimite.strategy.IRateLimiterStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @program: FlowLimit
 * @ClassName RateLimiterStrategyFactory
 * @description: 限流策略工厂，通过Spring IOC自动注入并注册所有策略
 * @author: zs宝
 * @create: 2025-09-20 20:39
 * @Version 1.0
 **/
@Component
public class RateLimiterStrategyFactory {
    private static final Logger logger = LoggerFactory.getLogger(RateLimiterStrategyFactory.class);
    //存储所有限流策略的HashMap，key为策略名称，value为策略实例
    private final Map<String, IRateLimiterStrategy> strategyMap=new HashMap<>();

    /**
     * 构造函数注入：Spring会自动将所有RateLimiterStrategy接口的实现类注入到该列表
     */
    public RateLimiterStrategyFactory(List<IRateLimiterStrategy> rateLimiterStrategyList){
        logger.info("RateLimiterStrategyFactory 获取所有限流策略");
        for(IRateLimiterStrategy strategy:rateLimiterStrategyList){
            String strategyName=getRatelimiteStrategyName(strategy);
            strategyMap.put(strategyName,strategy);
            System.out.println("已自动注册限流策略: " + strategyName + " -> " +
                    strategy.getClass().getSimpleName());
        }
        logger.info("RateLimiterStrategyFactory 获取所有限流策略成功");
    }

    public String getRatelimiteStrategyName(IRateLimiterStrategy strategy){
        //先检查是否有对应的注解RateLimiteStrategyName，有的话用注解中的value值
        RateLimiteStrategyName annotation = strategy.getClass().getAnnotation(RateLimiteStrategyName.class);
        if (annotation != null && !annotation.value().isEmpty()) {
            return annotation.value();
        }
        //没有该注解，用类名的全大写作为key
        String key = strategy.getClass().getSimpleName().toUpperCase();
        return key;
    }
    /**
     * 根据策略名称获取策略实例
     */
    public IRateLimiterStrategy getStrategy(String strategyName) {
        IRateLimiterStrategy strategy = strategyMap.get(strategyName);
        if(strategy==null){
            throw new IllegalArgumentException("未找到名为[" + strategyName + "]的限流策略");
        }
        return strategy;
    }

    /**
     * 获取所有已注册的策略名称
     */
    public String[] getAllStrategyNames() {
        return strategyMap.keySet().toArray(new String[0]);
    }

}
