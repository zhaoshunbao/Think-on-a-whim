package com.zshunbao.ratelimite.aop;

import com.zshunbao.ratelimite.annotation.RateLimiter;
import com.zshunbao.ratelimite.factory.RateLimiterStrategyFactory;
import com.zshunbao.ratelimite.strategy.IRateLimiterStrategy;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * @program: FlowLimit
 * @ClassName RateLimitAspect
 * @description: 限流AOP切面，拦截带有@RateLimiter注解的方法并应用限流策略
 * @author: zs宝
 * @create: 2025-09-16 20:40
 * @Version 1.0
 **/

@Component
@Aspect
public class RateLimitAspect {
    private static final Logger logger = LoggerFactory.getLogger(RateLimitAspect.class);
    private RateLimiterStrategyFactory rateLimiterStrategyFactory;

    public RateLimitAspect(RateLimiterStrategyFactory rateLimiterStrategyFactory) {
        this.rateLimiterStrategyFactory = rateLimiterStrategyFactory;
    }

    //aop切点
    @Pointcut("@annotation(com.zshunbao.ratelimite.annotation.RateLimiter)")
    public void aopPoint(){}

    @Around("aopPoint() && @annotation(rateLimiter)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimiter rateLimiter) throws Throwable {
        //默认进行ip限流
        //获得IP
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            // 非 Web 场景：可选择放行/拒绝/使用默认 key
            throw new IllegalStateException("No request context for rate limiting");
        }
        HttpServletRequest request = attrs.getRequest();
        String ip = getClientIp(request);
        //获取接口名称用于拼凑出键
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String methodName = signature.getMethod().getName();
        String key=methodName+":"+ip;
        //通过自定义注解获得策略名称
        String strategyName = rateLimiter.strategy();
        // 获取对应的限流策略
        IRateLimiterStrategy strategy = rateLimiterStrategyFactory.getStrategy(strategyName);
        // 尝试获取令牌
        boolean allowed = strategy.tryAcquire(key, rateLimiter.limit(), rateLimiter.period());
        if(!allowed){
            //限流走指定的限流方法
            return fallbackMethodResult(joinPoint,rateLimiter.fallbackMethod());
        }
        //不限流放行
        return joinPoint.proceed();
    }

    /**
     * 调用用户配置的回调方法，当拦截后，返回回调结果。
     */
    private Object fallbackMethodResult(JoinPoint jp, String fallbackMethod) throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        Signature signature = jp.getSignature();
        MethodSignature methodSignature = (MethodSignature) signature;
        Method method = jp.getTarget().getClass().getMethod(fallbackMethod, methodSignature.getParameterTypes());
        return method.invoke(jp.getThis(),jp.getArgs());
    }

    /**
     * 获取客户端真实IP
     */
    private String getClientIp(HttpServletRequest request) {
        String[] candidates = {
                "X-Forwarded-For", "X-Real-IP", "Forwarded",
                "Proxy-Client-IP", "WL-Proxy-Client-IP"
        };
        for (String h : candidates) {
            String v = request.getHeader(h);
            if (v != null && !v.isEmpty() && !"unknown".equalsIgnoreCase(v)) {
                // X-Forwarded-For 可能是 "client, proxy1, proxy2"
                String ip = v.split(",")[0].trim();
                return "::1".equals(ip) ? "127.0.0.1" : ip;
            }
        }
        String ip = request.getRemoteAddr();
        return "::1".equals(ip) ? "127.0.0.1" : ip;
    }

}
