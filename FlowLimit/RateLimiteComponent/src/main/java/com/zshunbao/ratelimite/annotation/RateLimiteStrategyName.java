package com.zshunbao.ratelimite.annotation;

import java.lang.annotation.*;

/**
 * @program: FlowLimit
 * @ClassName RateLimiteConstants
 * @description: 用于标注每种策略容器名
 * @author: zs宝
 * @create: 2025-09-19 21:17
 * @Version 1.0
 **/
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Documented
public @interface RateLimiteStrategyName {
    //容器名称
    String value();
}
