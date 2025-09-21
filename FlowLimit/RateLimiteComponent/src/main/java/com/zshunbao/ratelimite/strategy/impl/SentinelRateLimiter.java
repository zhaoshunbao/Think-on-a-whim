package com.zshunbao.ratelimite.strategy.impl;

import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import com.zshunbao.ratelimite.annotation.RateLimiteStrategyName;
import com.zshunbao.ratelimite.common.RateLimiteConstants;
import com.zshunbao.ratelimite.strategy.IRateLimiterStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @program: FlowLimit
 * @ClassName SentinelRateLimiter
 * @description:
 * @author: zs宝
 * @create: 2025-09-21 10:57
 * @Version 1.0
 **/
@Component// 让工厂用名称拿到它
@RateLimiteStrategyName(RateLimiteConstants.SENTINEL)
public class SentinelRateLimiter implements IRateLimiterStrategy {
    private static final Logger logger = LoggerFactory.getLogger(SentinelRateLimiter.class);

    /** 本地缓存已设置过的资源阈值，避免每次都重装规则（简单去抖） */
    private final Map<String, Double> installedQpsCache = new ConcurrentHashMap<>();

    @Override
    public boolean tryAcquire(String key, int limit, int period) {
        if (period <= 0) period = 1;
        double qps = ((double) limit) / period; // 映射为每秒平均速率

        //确保该资源已存在或更新到目标 QPS 的规则
        ensureFlowRule(key, qps);
        //尝试进入名为 resourceKey 的 Sentinel 资源
        logger.info("sentinel 限流 key:{}",key);
        try (Entry ignored = SphU.entry(key)) {
            logger.info("sentinel 限流成功 key:{}",key);
            return true; // 放行
        } catch (BlockException ex) {
            logger.info("sentinel 限流失败 key:{}",key);
            return false; // 被限流或降级
        }
    }

    /** 按需创建/更新 QPS 规则（简单合并到全量规则后 load） */
    private void ensureFlowRule(String resource, double qps) {
        //先查缓存：若该资源的 QPS 与目标 qps 几乎相等（浮点数允许极小差），直接返回以减少不必要的规则装载。
        Double old = installedQpsCache.get(resource);
        if (old != null && Math.abs(old - qps) < 1e-6) {
            return; // 阈值没变，无需更新
        }

        // 取出现有规则，替换/追加该 resource 的规则
        //从 FlowRuleManager 取出当前所有限流规则，复制成可修改的 ArrayList
        List<FlowRule> all = new ArrayList<>(Optional.ofNullable(FlowRuleManager.getRules()).orElse(Collections.emptyList()));

        boolean replaced = false;
        //遍历找同名资源的规则：
        //找到 → 用新规则替换（更新 QPS/行为等参数）
        for (int i = 0; i < all.size(); i++) {
            FlowRule r = all.get(i);
            if (resource.equals(r.getResource())) {
                FlowRule nr = buildQpsRule(resource, qps);
                all.set(i, nr);
                replaced = true;
                break;
            }
        }
        //没找到 → 说明是首次给该资源加规则，直接追加。
        if (!replaced) {
            all.add(buildQpsRule(resource, qps));
        }

        FlowRuleManager.loadRules(all);
        installedQpsCache.put(resource, qps);
    }

    private FlowRule buildQpsRule(String resource, double qps) {
        FlowRule rule = new FlowRule();
        rule.setResource(resource);
        //基于QPS限流（另一种是并发线程数
        rule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        //// Sentinel 要求 >0
        rule.setCount(Math.max(qps, 0.000001));
        // 可选：阈值控制行为（直接拒绝/排队等待/预热）
        rule.setControlBehavior(RuleConstant.CONTROL_BEHAVIOR_DEFAULT); // 直接拒绝
        // rule.setControlBehavior(RuleConstant.CONTROL_BEHAVIOR_RATE_LIMITER); // 匀速排队
        rule.setWarmUpPeriodSec(10);
        return rule;
    }
}
