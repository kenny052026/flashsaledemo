-- KEYS[1]: stock key (flashsale:stock:productId)
-- KEYS[2]: user order key (flashsale:user_ordered:userId:date)
-- Ràng buộc bắt buộc: Mỗi user chỉ được mua 1 sản phẩm flash sale trong 1 ngày
-- X -> KEYS[2]: user order key (flashsale:user_ordered:userId:productId:date)

-- 1. Check if the product exists in the Redis system
local isStockExist = redis.call('exists', KEYS[1])
if isStockExist == 0 then
    return -2 -- Error code: Product not pre-warmed or does not exist
end

-- 2. Check if the user has already purchased
local hasBought = redis.call('exists', KEYS[2])
if hasBought == 1 then
    return -1 -- User has already purchased in this campaign
end

-- 3. Check and decrement stock
local stock = tonumber(redis.call('get', KEYS[1]))
if stock and stock > 0 then
    redis.call('decr', KEYS[1])
    -- Record that the user has purchased, expires in 24h for cache cleanup
    redis.call('set', KEYS[2], '1', 'EX', 86400)
    return 1 -- Success
end

return 0 -- Out of stock