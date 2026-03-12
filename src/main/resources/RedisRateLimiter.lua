-- 令牌桶 key（按业务场景区分）
local majorValue = KEYS[1]
local minorValue = KEYS[2]

-- 速率（令牌/秒）、桶容量、当前时间（毫秒级）
local rate = tonumber(ARGV[1])
local burst = tonumber(ARGV[2])
local now = tonumber(ARGV[3])

-- 上次填充时间、剩余令牌数（默认桶满）
local last_time = tonumber(redis.call('hget', majorValue, minorValue..'-last-time') or 0)
local remain = tonumber(redis.call('hget', majorValue, minorValue..'-remain') or burst)

-- 计算时间差，补充令牌（毫秒转秒）
local delta = math.min(remain + (now - last_time) / 1000 * rate, burst)

if delta >= 1 then
    -- 扣减1个令牌，更新状态
    redis.call('hmset', majorValue, minorValue..'-last-time', now, minorValue..'-remain', delta - 1)
    redis.call('expire', majorValue, 3600) -- 1小时过期，避免key堆积
    return 1 -- 成功获取令牌
else
    return 0 -- 无令牌，限流
end