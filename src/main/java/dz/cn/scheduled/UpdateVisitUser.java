package dz.cn.scheduled;

import dz.cn.Interceptor.RecordVisitPeopleInterceptor;
import dz.cn.entity.DO.VisitUser;
import dz.cn.mapper.VisitUserMapper;
import dz.cn.util.RedisUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class UpdateVisitUser {

    @Resource
    private VisitUserMapper visitUserMapper;

    @Resource
    private RedisUtil redisUtil;

    @Async
    @Scheduled(cron = "0 0 0 * * ?") // 每天晚上 0 点执行
    public void asyncTask() {
        log.info("====== 开始更新访客信息 ======");
        // 获取缓存中的访客数据
        Map<String, Date> entries =
                redisUtil.HASH.entries(
                        RecordVisitPeopleInterceptor.GLOBAL_VISIT_USER_KEY,
                        String.class,
                        Date.class
                );

        // 获取数据库中所有的访客数据
        List<VisitUser> visitUsers = visitUserMapper.selectList(null);
        visitUsers.forEach(v -> {
            String ip = v.getIp();
            Date date = entries.get(ip);
            if(date == null) {
                // 说明数据中有的数据，缓存中却没有，这基本不可能
                log.error("数据库中存在访问者的 ip: {} 但是，缓存中却没有！",ip);
            } else {
                // 更新数据库中的访问时间
                v.setVisitTime(date);
                // 移除已经更新过的数据
                entries.remove(ip);
            }
        });

        // 获取旧的访客数量
        int oldCount = visitUsers.size();

        // 对于不存在数据库中的访客数据，进行插入
        entries.forEach((ip,date) -> {
            VisitUser visitUser = new VisitUser();
            visitUser.setIp(ip);
            visitUser.setVisitTime(date);
            visitUsers.add(visitUser);
        });

        // 获取新的访客数量
        int newCount = visitUsers.size() - oldCount;

        // 向数据库中插入数据，利用 MySQL 的性质，对于不存在的数据进行插入，对于存在的数据进行更新
        visitUserMapper.insertBatch(visitUsers);

        log.info("====== 更新访客数量为：{} ======",oldCount);
        log.info("====== 新增访客数量为: {} ======",newCount);
    }
}
