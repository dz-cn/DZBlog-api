package dz.cn.util;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@Slf4j
@Component
public class RedisRateLimiter {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static final RedisScript<Long> RATE_LIMIT_SCRIPT;

    static {
        RATE_LIMIT_SCRIPT = new DefaultRedisScript<>();
        try {
            // 将Lua文件放在resources目录下
            org.springframework.core.io.Resource resource = new ClassPathResource("RedisRateLimiter.lua");
            String scriptContent = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
            ((DefaultRedisScript<Long>) RATE_LIMIT_SCRIPT).setScriptText(scriptContent);
            log.info("令牌桶Lua脚本加载成功！");
        } catch (IOException e) {
            log.error("令牌桶Lua脚本加载失败！", e);
        }
        ((DefaultRedisScript<Long>) RATE_LIMIT_SCRIPT).setResultType(Long.class);
    }
    /**
     * 申请令牌
     *
     * @param majorValue 业务 主键（如"rate_limit:order_topic"）
     * @param minorValue 辅键 的具体的值
     * @param rate  令牌速率（个/秒）
     * @param burst 桶容量
     * @return true=成功，false=限流
     */
    public boolean tryAcquire(String majorValue, String minorValue, double rate, int burst) {
        Long result = stringRedisTemplate.execute(
                RATE_LIMIT_SCRIPT,
                Arrays.asList(majorValue, minorValue),
                String.valueOf(rate),
                String.valueOf(burst),
                String.valueOf(System.currentTimeMillis())
        );
        return result == 1;
    }
}
