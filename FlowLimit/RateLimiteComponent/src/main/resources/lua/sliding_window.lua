-- 滑动窗口限流Lua脚本
-- KEYS[1]: 限流键（包含IP）
-- ARGV[1]: 窗口大小（毫秒）
-- ARGV[2]: 限流次数
-- ARGV[3]: 当前时间戳（毫秒）

-- 1、参数校验
if #KEYS ~=1 or #ARGV ~=3 then
    -- 参数错误
    return 0
end

-- 2、参数解析（由字符串强制转为数字）
local key=KEYS[1];
local windowSize=tonumber(ARGV[1])
local limit=tonumber(ARGV[2])
local currentTime=tonumber(ARGV[3])

-- 3、验证参数有效性
if not windowSize or not limit or not currentTime then
    return 0
end

-- 4. 计算窗口边界，移除窗口外的请求记录
local minTime=currentTime-windowSize
-- 删除有序集合中，分数（score）在 [min, max] 区间的所有元素。
redis.call('ZREMRANGEBYSCORE',key,0,minTime)

-- 5. 统计当前窗口请求数，判断是否限流
-- 返回有序集合（Sorted Set）key 中的元素数量。
local count =redis.call('ZCARD',key)

if count < limit then
    -- 允许访问：添加当前请求时间戳（加随机数避免重复）
    -- currentTime：当前时间戳（毫秒）。
    --..：Lua 的字符串拼接运算符。
    --math.random(100000)：生成 1 ~ 100000 的随机数。
    --拼接结果：例如 "1695234567890:12345"。
    --目的：保证 member 值唯一。
    --如果只用 currentTime 作为 member，同一毫秒内多个请求就会覆盖（因为 ZSET 的 member 必须唯一）。
    --加上随机数后，即使同一毫秒有很多请求，也能插入多个不重复的元素。
    local member=currentTime .. ":" .. math.random(100000)
    redis.call('ZADD',key,currentTime,member)
    -- 设置过期时间（毫秒级，窗口+1000ms，自动清理过期键）
    redis.call('PEXPIRE',key,windowSize+1000)
    -- 1=允许访问
    return 1
end

-- 0=拒绝访问（超出限流）
return 0
