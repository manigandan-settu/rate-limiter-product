-- Fixed-window rate limiter Lua script
-- KEYS[1] = key
-- ARGV[1] = limit
-- ARGV[2] = window (seconds)
-- ARGV[3] = now (epoch seconds)
local key = KEYS[1]
local limit = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
-- increment counter
local current = redis.call("INCR", key)
if current == 1 then
    redis.call("EXPIRE", key, window)
end
if current > limit then
    local ttl = redis.call("TTL", key)
    return {0, current, ttl}
end
local ttl = redis.call("TTL", key)
return {1, current, ttl}

