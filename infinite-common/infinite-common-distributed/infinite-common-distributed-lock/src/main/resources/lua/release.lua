if redis.call("exists", KEYS[1]) ==0 then
    return 'true'
end

if redis.call('get',KEYS[1]) == ARGV[1] then
    return tostring(redis.call('del',KEYS[1]) == 1)
else
    return 'false'
end