package dz.cn.annotation.aspect;
import com.alibaba.fastjson2.JSON;
import dz.cn.annotation.ReloadCache;
import dz.cn.kafka.Producer;
import dz.cn.util.Result;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.annotation.Order;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Aspect // 标识这是一个切面类，用于实现面向切面编程（AOP）
@Order(3) // 指定该切面的执行优先级，数字越小优先级越高
@Component // 将该类注册为 Spring Bean
public class ReloadCacheAspect {

    @Resource
    private Producer producer;

    // SpEL解析器（全局单例，避免重复创建）
    private final ExpressionParser spelParser = new SpelExpressionParser();
    // 参数名解析器（用于绑定方法参数，识别pushPostDTO等参数名）
    private final DefaultParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();


    @Pointcut("@annotation(dz.cn.annotation.ReloadCache)")
    public void ReloadCache() {}

    @Around("ReloadCache()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        // 获取 @AutoLog 注解的属性（如操作描述）
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        ReloadCache reloadCache = method.getAnnotation(ReloadCache.class);
        String[] value = reloadCache.value();
        int code = reloadCache.code();

        // 执行目标方法（业务逻辑）
        Object result = joinPoint.proceed();

        if(result instanceof Result<?> && ((Result<?>) result).getCode() == code) {
            // 核心：解析SpEL表达式，得到真实的缓存key列表
            List<String> effectiveCacheKeys = resolveCacheKeys(joinPoint, method, value);
            // 发送更新缓存的消息
            producer.kafkaSend("reloadCache", JSON.toJSONString(effectiveCacheKeys));
        }
        return result;
    }

    /**
     * 解析缓存key：静态key直接返回，SpEL表达式解析为真实key，空值过滤
     */
    private List<String> resolveCacheKeys(ProceedingJoinPoint joinPoint, Method method, String[] rawKeys) {
        if (rawKeys == null || rawKeys.length == 0) {
            return Collections.emptyList();
        }

        // 构建SpEL上下文：绑定方法参数（让#pushPostDTO能被识别）
        StandardEvaluationContext spelContext = new MethodBasedEvaluationContext(
                joinPoint.getTarget(), // 目标对象
                method, // 目标方法
                joinPoint.getArgs(), // 方法参数值
                parameterNameDiscoverer // 参数名解析器
        );

        // 遍历解析每个key
        return Arrays.stream(rawKeys)
                .map(rawKey -> {
                    if (rawKey == null || rawKey.trim().isEmpty()) {
                        return null;
                    }
                    // 判断是否为SpEL表达式（包含#即为动态表达式）
                    if (rawKey.contains("#")) {
                        try {
                            // 解析你的SpEL表达式：#pushPostDTO.id != null ? 'post-' + #pushPostDTO.id : null
                            String dynamicKey = spelParser.parseExpression(rawKey)
                                    .getValue(spelContext, String.class);
                            // 空值处理：null/空字符串都过滤
                            return (dynamicKey == null || dynamicKey.trim().isEmpty()) ? null : dynamicKey.trim();
                        } catch (Exception e) {
                            log.error("解析SpEL表达式失败，原始key：{}，异常信息：{}", rawKey, e.getMessage(), e);
                            return null; // 解析失败则跳过该key
                        }
                    } else {
                        // 静态key：直接返回
                        return rawKey.trim();
                    }
                })
                .filter(Objects::nonNull) // 过滤null/空值
                .collect(Collectors.toList());
    }
}
