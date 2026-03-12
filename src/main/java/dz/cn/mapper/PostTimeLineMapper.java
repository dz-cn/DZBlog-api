package dz.cn.mapper;

import dz.cn.entity.DO.PostTimeLine;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import dz.cn.entity.VO.TimeLineDescriptionVO;

import java.util.List;

/**
* @author dz_cn
* @description 针对表【post_time_line】的数据库操作Mapper
* @createDate 2025-12-11 14:29:37
* @Entity dz.cn.entity.DO.PostTimeLine
*/
public interface PostTimeLineMapper extends BaseMapper<PostTimeLine> {

    /**
     * 查询所有时间轴
     * @return 时间轴
     */
    List<PostTimeLine> selectAllOrderByTime(Long postId);

    /**
     * 根据postId查询时间轴描述
     * @param postId 文章id
     * @return 时间轴描述
     */
    List<TimeLineDescriptionVO> selectDescriptionById(long postId);
}




