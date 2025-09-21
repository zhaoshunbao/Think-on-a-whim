package com.zshunbao.ratelimite.common;

/**
 * @program: FlowLimit
 * @ClassName RateLimiteConstants
 * @description:
 * @author: zs宝
 * @create: 2025-09-19 20:56
 * @Version 1.0
 **/

public class RateLimiteConstants {
    //定义限流策略
    public static final String LOCAL_GUAVA="GUAVA";
    public static final String REDIS_SLIDE_WINDOW="REDIS_SLIDE_WINDOW";
    public static final String REDIS_TOKEN_BUCKET="REDIS_TOKEN_BUCKET";
    public static final String REDISSION="REDISSION";
    public static final String SENTINEL="SENTINEL";
    public static final String BUCKET4J="BUCKET4J";

    //定义限流存储键
    public static final String REDIS_SLIDING_WINDOW_KEY ="rate_limit:sliding_window:";
    public static final String REDIS_TOKEN_BUCKET_KEY="rate_limit:token_bucket:";
    public static final String REDISSION_KEY="rate_limit:redission:";
    public static final String BUCKET4J_KEY="rate_limit:bucket4j:";

}
