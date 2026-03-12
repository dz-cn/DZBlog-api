package dz.cn.annotation;


import java.lang.annotation.*;
import java.util.List;

@Target(ElementType.METHOD) // 表示修饰方法
@Retention(RetentionPolicy.RUNTIME) // 注解保留到运行时（AOP 需要反射获取）
@Documented // 生成文档时包含该注解
public @interface ReloadCache {

    // 要更新缓存的 key
    String[] value() default "";

    // 状态码，只有当状态码为 code 时，才会更新缓存
    int code() default 200;
}
