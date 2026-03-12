package dz.cn.service;

import dz.cn.util.Result;

public interface RecordService {

    /**
     * 获取访问人数
     * @return
     */
    Result<?> getVisitCount();
}
