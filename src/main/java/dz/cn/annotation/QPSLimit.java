package dz.cn.annotation;

import java.lang.annotation.*;

@Target(ElementType.METHOD) // 表示修饰方法
@Retention(RetentionPolicy.RUNTIME) // 注解保留到运行时（AOP 需要反射获取）
@Documented // 生成文档时包含该注解
public @interface QPSLimit {

    // 在 Redis 中的 Hash 的存储键名，一般固定
    String key() default "dz-blog-qps";

    // 每秒产生的令牌数
    double rate() default 50;

    // 桶的最大容量
    int burst() default 50;

    // 是否是异步操作
    boolean async() default false;
}
