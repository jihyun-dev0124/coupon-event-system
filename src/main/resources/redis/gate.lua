local metaKey = KEYS[1]
local issuedKey = KEYS[2]
local stockKey = KEYS[3]
local memberId = ARGV[1]

-- 0) meta 존재 확인 (워밍업/등록 여부)
if redis.call('EXISTS', metaKey) == 0 then
    return 'NOT_REGISTERED'
end

-- 1) meta 조회
local openAt = tonumber(redis.call('HGET', metaKey, 'open_at') or '0')
local closedAt = tonumber(redis.call('HGET', metaKey, 'closed_at') or '0')
local limitType = redis.call('HGET', metaKey, 'limit_type') or ''

-- 2) 현재 시간 (Redis 서버 기존)
local now =tonumber(redis.call('TIME')[1])

-- 3) 오픈 전/종료 후 차단
if(now < openAt) then
    return 'NOT_OPEN_YET'
end
if(closedAt > 0 and now >= closedAt) then
    return 'CLOSED'
end

-- 4) 중복 발급 차단
if redis.call('SISMEMBER', issuedKey, memberId) == 1 then
    return 'ALREADY_ISSUED'
end

-- 5) 선착순이면 재고 확인 / 차감
if limitType == 'LIMIT' then
    local stock = tonumber(redis.call('GET', stockKey) or '-1')
    if stock <= 0 then
        return 'SOLD_OUT'
    end
    redis.call('DECR', stockKey)

    -- TTL 보정(안전장치)
    redis.call('EXPIREAT', stockKey, closedAt)
end

-- 6) 발급 이력 기록 + TTL 보정
redis.call('SADD', issuedKey, memberId)
redis.call('EXPIREAT', issuedKey, closedAt)

-- 7) meta도 ttl 보장
redis.call('EXPIREAT', metaKey, closedAt)

return 'OK'
