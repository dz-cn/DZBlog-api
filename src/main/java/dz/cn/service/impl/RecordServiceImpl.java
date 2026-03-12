package dz.cn.service.impl;

import dz.cn.Interceptor.RecordVisitPeopleInterceptor;
import dz.cn.service.RecordService;
import dz.cn.util.RedisUtil;
import dz.cn.util.Result;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;


@Service
public class RecordServiceImpl implements RecordService {
    @Resource
    private RedisUtil redisUtil;

    @Override
    public Result<?> getVisitCount() {
        return Result.OK.data(redisUtil.HASH.size(RecordVisitPeopleInterceptor.GLOBAL_VISIT_USER_KEY));
    }
}
