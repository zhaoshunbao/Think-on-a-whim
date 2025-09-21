package com.zshunbao.ratelimite.strategy;

/**
 * @program: FlowLimit
 * @ClassName IRateLimiterStrategy
 * @description: 限流策略接口，定义所有限流算法的标准
 * @author: zs宝
 * @create: 2025-09-19 21:36
 * @Version 1.0
 **/
public interface IRateLimiterStrategy {
    /**
     * 尝试获取访问权限
     * @param key 键
     * @param limit 时间窗口内最大请求数
     * @param period 时间窗口，单位：秒
     * @return 是否允许访问
     */
    boolean tryAcquire(String key,int limit,int period);
}
