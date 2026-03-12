package dz.cn.annotation.aspect;

import dz.cn.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

@Slf4j
@Aspect // 标识这是一个切面类，用于实现面向切面编程（AOP）
@Order(1) // 指定该切面的执行优先级，数字越小优先级越高
@Component // 将该类注册为 Spring Bean
public class LogAspect {

    // 通过 @Pointcut 注解
    // @annotation(...)	按方法是否被指定注解标记匹配
    // execution(...)	按方法的类路径、返回值、参数匹配
    @Pointcut("@annotation(dz.cn.annotation.AutoLog)")
    public void AutoLog() {} // 本身不执行任何业务逻辑，它的核心价值是给切入点表达式起一个可复用的名字

    // 参数相关的颜色常量
    private static final String ANSI_RESET = "\u001B[0m";    // 重置颜色
    private static final String ANSI_CYAN = "\u001B[36m";    // 青色文本（用于参数名）
    private static final String ANSI_PURPLE = "\u001B[35m";  // 紫色文本（用于参数值）
    private static final String ANSI_BLUE = "\u001B[34m";     // 蓝色文本
    private static final String ANSI_GREEN = "\u001B[32m";   // 绿色文本
    private static final String ANSI_YELLOW = "\u001B[33m";  // 黄色文本

    // 环绕通知：拦截并增强匹配的方法
    @Around("AutoLog()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date());
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String name = signature.getName();
        String[] parameterNames = signature.getParameterNames();
        Object[] parameters = joinPoint.getArgs();

        // 获取 @AutoLog 注解的属性（如操作描述）
        // Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        // AutoLog autoLog = method.getAnnotation(AutoLog.class);

        // 执行增强逻辑（如记录开始时间）
        long startTime = System.currentTimeMillis();

        // 执行目标方法（业务逻辑）
        Object result = joinPoint.proceed();

        // 执行后置增强（如记录结束时间）
        long endTime = System.currentTimeMillis();

        String message = "";
        if(result instanceof Result<?>)
            message = ((Result<?>) result).getMsg();

        // 核心优化：所有分隔符强制对齐，宽度适配你的实际日志场景
        StringBuilder sb = new StringBuilder();
        sb.append("【").append(ANSI_GREEN).append(String.format("%-30s", name).replace(' ', '-')).append(ANSI_RESET).append("】"  // 接口名固定20位
        ).append(" 耗时: ").append(ANSI_YELLOW).append(String.format("%6d", (endTime - startTime)).replace(' ', '-')).append(ANSI_RESET  // 耗时右对齐5位（ms前统一空格）
        ).append(" ms，返回结果: ").append(ANSI_CYAN).append(message).append(ANSI_RESET).append(" 参数: ");  // 去掉多余空格，靠前面的占位符对齐

        for(int i = 0; i < parameters.length; i++) {
            sb.append(ANSI_CYAN).append(parameterNames[i]).append(ANSI_RESET).append(": ").append(ANSI_PURPLE).append(parameters[i]).append(ANSI_RESET);
            if(i != parameters.length - 1) sb.append(", ");
        }

        log.info(sb.toString());
        return result;
    }
}
