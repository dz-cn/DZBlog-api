package dz.cn;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync // 开启异步
@EnableScheduling // 开启定时任务
@SpringBootApplication
@MapperScan("dz.cn.mapper")
public class DZBlogApplication {
    public static void main(String[] args) {
        SpringApplication.run(DZBlogApplication.class,args);
    }
}
