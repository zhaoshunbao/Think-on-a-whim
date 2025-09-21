-- 令牌桶限流Lua脚本（与Java参数一致，返回1/0）
-- KEYS[1]: 限流键名(包含IP)
-- ARGV[1]: 当前时间戳(毫秒)
-- ARGV[2]: 桶容量（整数）
-- ARGV[3]: 每秒生成的令牌数（可为小数）
-- ARGV[4]: 本次请求需要的令牌数（整数）

-- 1、参数校验
if #KEYS ~=1 or #ARGV ~=4 then
    -- 参数错误
    return 0
end

-- 2、参数解析（由字符串强制转为数字）
local key = KEYS[1]
local currentTime = tonumber(ARGV[1])
local capacity = tonumber(ARGV[2])
local ratePerSec = tonumber(ARGV[3])
local required = tonumber(ARGV[4])

-- 3、验证参数有效性
if not currentTime or not capacity or not ratePerSec or not required then
    return 0
end
if capacity <= 0 or ratePerSec <= 0 or required <= 0 then
    return 0
end
if required > capacity then
    return 0
end

-- 4、读取当前桶状态
-- HMGET key field1 field2 ...：从哈希表 key 中取多个字段的值。
--这里取 tokens 和 lastTime 两个字段：
--tokens：桶里当前剩余的令牌数。
--lastTime：上一次填充令牌的时间戳。
local vals=redis.call('HMGET',key,'tokens','lastTime')
local tokens = tonumber(vals[1])
local lastTime = tonumber(vals[2])
if tokens == nil then tokens = capacity end
if lastTime == nil then lastTime = currentTime end

-- 5、令牌补充（按时间流逝生成令牌）
local elapsed=(currentTime-lastTime)/1000
if elapsed < 0 then elapsed = 0 end
-- 根据经过的时间，按令牌生成速率 ratePerSec 增加令牌。
local newTokens=tokens+elapsed*ratePerSec
if newTokens > capacity then
    newTokens = capacity
end

-- 6、判断是否可以消费
if newTokens >= required then
    newTokens=newTokens-required
    --写回状态
    redis.call('HSET',key,'tokens', newTokens, 'lastTime', currentTime)
    -- TTL：桶从当前剩余到满桶所需时间 + 60s，至少60s
    local ttl=math.ceil((capacity - newTokens) / ratePerSec)+60
    if ttl <60 then ttl=60 end
    -- 避免key无限增长
    redis.call('EXPIRE', key, ttl)
    return 1
else
    -- 写回状态（即使失败也记录时间和令牌数）
    redis.call('HSET', key, 'tokens', newTokens, 'lastTime', currentTime)
    local ttl = math.ceil((capacity - newTokens) / ratePerSec) + 60
    if ttl < 60 then ttl = 60 end
    redis.call('EXPIRE', key, ttl)
    return 0
end