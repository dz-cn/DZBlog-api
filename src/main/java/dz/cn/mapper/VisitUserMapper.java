package dz.cn.mapper;
import org.apache.ibatis.annotations.Param;
import java.util.Collection;

import dz.cn.entity.DO.VisitUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
* @author dz_cn
* @description 针对表【visit_user】的数据库操作Mapper
* @createDate 2025-11-27 11:23:54
* @Entity dz.cn.entity.DO.VisitUser
*/
@Mapper
public interface VisitUserMapper extends BaseMapper<VisitUser> {

    /**
     * 根据 ip 获取访问次数对象
     */
    VisitUser getVisitUserByIp(@Param("ip") String ip);

    /**
     * 批量插入
     * @param visitUserCollection 访问用户集合
     */
    void insertBatch(@Param("visitUserCollection") Collection<VisitUser> visitUserCollection);
}




