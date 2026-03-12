package dz.cn.annotation.aspect;

import com.alibaba.fastjson2.JSON;
import dz.cn.annotation.QPSLimit;
import dz.cn.kafka.Producer;
import dz.cn.util.RedisRateLimiter;
import dz.cn.util.Result;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.io.Serial;
import java.io.Serializable;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Aspect // 标识这是一个切面类，用于实现面向切面编程（AOP）
@Order(2) // 指定该切面的执行优先级，数字越小优先级越高
@Component // 将该类注册为 Spring Bean
public class QPSLimitAspect {

    @Resource
    private RedisRateLimiter redisRateLimiter;

    @Resource
    private Producer producer;

    // 1. 定义ThreadLocal标记：是否跳过QPS限流
    private static final ThreadLocal<Boolean> SKIP_QPS_LIMIT = new ThreadLocal<>();


    @Pointcut("@annotation(dz.cn.annotation.QPSLimit)")
    public void QPS() {}

    @Around("QPS()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        // 步骤1：判断ThreadLocal标记，若为true则直接放行
        Boolean skip = SKIP_QPS_LIMIT.get();
        if (Boolean.TRUE.equals(skip)) {
            try {
                return joinPoint.proceed();
            } finally {
                clearSkipQPSLimit();
            }
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        QPSLimit qpsLimit = signature.getMethod().getAnnotation(QPSLimit.class);
        String key = qpsLimit.key();
        double rate = qpsLimit.rate();
        int burst = qpsLimit.burst();
        boolean ancy = qpsLimit.async();

        // 获取令牌，判断是否能访问接口
        boolean acquire = redisRateLimiter.tryAcquire(key,signature.getMethod().getName(), rate, burst);
        if (!acquire) {
            return Result.SERVICE_BUSY;
        } else {
            // 如果是异步操作，则直接发送消息到kafka，进行异步操作
            if(ancy) {
                producer.kafkaSend("QPS",JSON.toJSONString(MethodInvokeInfo.build(joinPoint)));
                return Result.ACCEPTED;
            } else {
                // 如果是同步操作，这直接执行
                return joinPoint.proceed();
            }
        }
    }

    // 2. 提供设置标记的静态方法（供异步消费逻辑调用）
    public static void setSkipQPSLimit(boolean skip) {
        SKIP_QPS_LIMIT.set(skip);
    }

    // 3. 提供清除标记的方法
    private static void clearSkipQPSLimit() {
        SKIP_QPS_LIMIT.remove();
    }

    @Data
    public static class MethodInvokeInfo implements Serializable {
        @Serial
        private static final long serialVersionUID = 13453532143532L;

        // 反射核心信息
        private String className;
        private String methodName;
        private String[] parameterTypeNames;
        private Map<String, String> argsMap;
        private boolean isStatic;
        private String[] parameterNames;

        // 空构造（JSON反序列化需要）
        public MethodInvokeInfo() {}

        // 构建方法（内部调用，封装切点信息）
        public static MethodInvokeInfo build(ProceedingJoinPoint joinPoint) {
            MethodInvokeInfo info = new MethodInvokeInfo();
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            java.lang.reflect.Method method = signature.getMethod();

            // 1. 封装方法基础信息
            info.className = method.getDeclaringClass().getName();
            info.methodName = method.getName();
            info.isStatic = Modifier.isStatic(method.getModifiers());
            info.parameterNames = signature.getParameterNames();

            // 2. 封装参数类型（处理基本类型）
            Class<?>[] paramTypes = method.getParameterTypes();
            String[] paramTypeNames = new String[paramTypes.length];
            for (int i = 0; i < paramTypes.length; i++) {
                Class<?> type = paramTypes[i];
                paramTypeNames[i] = type.isPrimitive() ? "PRIMITIVE:" + type.getName() : type.getName();
            }
            info.parameterTypeNames = paramTypeNames;

            // 3. 封装入参（过滤不可序列化对象）
            Object[] args = joinPoint.getArgs();
            Map<String, String> argsMap = new HashMap<>();
            for (int i = 0; i < info.parameterNames.length; i++) {
                argsMap.put(info.parameterNames[i], serializeArg(args[i]));
            }
            info.argsMap = argsMap;

            return info;
        }

        // 过滤不可序列化入参
        private static String serializeArg(Object arg) {
            if (arg == null)
                return null;

            // 过滤掉 HttpServletRequest 对象，该对象不推荐被序列化
            if (arg instanceof HttpServletRequest req) {
                String ip = req.getRemoteHost();
                Map<String, String> resMap = new HashMap<>();
                resMap.put("ip", ip);
                return JSON.toJSONString(resMap);
            }

            // 其他对象直接转换为 JSON
            return JSON.toJSONString(arg);
        }

        // 反射辅助方法：重建参数类型Class数组
        public Class<?>[] rebuildParamTypes() throws ClassNotFoundException {
            Class<?>[] types = new Class<?>[parameterTypeNames.length];
            for (int i = 0; i < parameterTypeNames.length; i++) {
                String typeName = parameterTypeNames[i];
                if (typeName.startsWith("PRIMITIVE:")) {
                    String primitive = typeName.substring("PRIMITIVE:".length());
                    types[i] = switch (primitive) {
                        case "int" -> Integer.class;
                        case "long" -> Long.class;
                        case "boolean" -> Double.class;
                        default -> Class.forName(primitive);
                    };
                } else {
                    types[i] = Class.forName(typeName);
                }
            }
            return types;
        }

        // 反射辅助方法：重建入参数组
        public Object[] rebuildArgs(Class<?>[] paramTypes) {
            Object[] args = new Object[parameterNames.length];
            for (int i = 0; i < parameterNames.length; i++) {
                args[i] = JSON.parseObject(argsMap.get(parameterNames[i]), paramTypes[i]);
            }
            return args;
        }
    }
}
