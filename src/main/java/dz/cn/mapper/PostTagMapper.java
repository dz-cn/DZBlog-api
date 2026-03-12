package dz.cn.mapper;
import org.apache.ibatis.annotations.Param;

import dz.cn.entity.DO.PostTag;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import dz.cn.entity.VO.SearchTagOrCategory;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
* @author dz_cn
* @description 针对表【post_tag】的数据库操作Mapper
* @createDate 2025-11-18 16:53:22
* @Entity dz.cn.entity.DO.PostTag
*/
@Mapper
public interface PostTagMapper extends BaseMapper<PostTag> {

    /**
     * 搜索标签
     * @param content 标签
     */
    List<SearchTagOrCategory> searchTags(String content);

    PostTag selectAllByTag(@Param("tag") String tag);
}




