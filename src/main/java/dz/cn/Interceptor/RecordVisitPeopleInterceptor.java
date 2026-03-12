package dz.cn.Interceptor;

import dz.cn.entity.DO.VisitUser;
import dz.cn.mapper.VisitUserMapper;
import dz.cn.util.RedisUtil;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import java.util.Date;
import java.util.List;

@Slf4j
@Component
public class RecordVisitPeopleInterceptor implements HandlerInterceptor {

    @Resource
    private VisitUserMapper visitUserMapper;

    @Resource
    private RedisUtil redisUtil;

    public static final String GLOBAL_VISIT_USER_KEY = "global-visit-user";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 在所有的方法执行前，记录可获得的访问者的所有信息
        String ip = request.getRemoteHost();
        redisUtil.HASH.put(GLOBAL_VISIT_USER_KEY,ip,new Date());
        return true;
    }

    @PostConstruct
    public void initVisitUser() {
        // 初始化所有访问者的信息数据
        List<VisitUser> visitUsers = visitUserMapper.selectList(null);
        visitUsers.forEach(v -> redisUtil.HASH.put(GLOBAL_VISIT_USER_KEY,v.getIp(),v.getVisitTime()));
        log.info("已经初始化 {} 位访者！",visitUsers.size());
    }
}
