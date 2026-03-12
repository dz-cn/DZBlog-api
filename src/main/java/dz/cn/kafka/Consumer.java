package dz.cn.kafka;

import com.alibaba.fastjson2.JSON;
import dz.cn.annotation.aspect.QPSLimitAspect;
import dz.cn.util.Result;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import java.util.List;


@Slf4j
@Component
public class Consumer {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private ApplicationContext applicationContext;

    @KafkaListener(topics = "${spring.kafka.topicName}")
    public void receive(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String key = record.key();
        log.info("接收到消息：{}", key);
        if ("reloadCache".equals(key)) {
            List<String> keys = JSON.parseArray(record.value(), String.class);
            stringRedisTemplate.delete(keys);
        } else if("QPS".equals(key)) {
            // 保证异步调用，只会执行一次
            QPSLimitAspect.setSkipQPSLimit(true);
            QPSLimitAspect.MethodInvokeInfo proceed = JSON.parseObject(record.value(), QPSLimitAspect.MethodInvokeInfo.class);
            try {
                // 1. 加载目标类
                Class<?> targetClass = Class.forName(proceed.getClassName());
                // 2. 获取Spring容器中的Bean实例（替换手动new）
                Object instance = null;
                if (!proceed.isStatic()) {
                    // 优先从容器获取Bean
                    try {
                        instance = applicationContext.getBean(targetClass);
                    } catch (Exception e) {
                        // 兼容：如果类不是Spring Bean（如工具类），再手动new
                        instance = targetClass.getDeclaredConstructor().newInstance();
                        log.warn("目标类{}非Spring Bean，手动创建实例", proceed.getClassName());
                    }
                }
                // 3. 反射获取方法
                Class<?>[] paramTypes = proceed.rebuildParamTypes();
                java.lang.reflect.Method method = targetClass.getDeclaredMethod(proceed.getMethodName(), paramTypes);
                method.setAccessible(true);
                // 4. 调用方法（此时instance是容器Bean，依赖已注入）
                Object result = method.invoke(instance, proceed.rebuildArgs(paramTypes));
                if(result instanceof Result<?> r) {
                    if(r.getCode() == 200 || r.getCode() == 201 || r.getCode() == 202 || r.getCode() == 204) {
                        log.info("QPS 异步调用成功：{}", r.getMsg());
                    } else {
                        log.error("QPS 异步调用失败：{}", r.getMsg());
                    }
                } else {
                    log.info("QPS 异步调用成功：{}", result);
                }
            } catch (Throwable e) {
                log.error("QPS 异步调用异常：{}", e.getMessage());
            }
        }
        // 手动提交
        ack.acknowledge();
    }
}
