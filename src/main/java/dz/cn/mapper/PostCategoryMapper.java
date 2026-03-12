package dz.cn.mapper;
import org.apache.ibatis.annotations.Param;

import dz.cn.entity.DO.PostCategory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import dz.cn.entity.VO.SearchTagOrCategory;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
* @author dz_cn
* @description 针对表【post_category】的数据库操作Mapper
* @createDate 2025-11-18 16:53:22
* @Entity dz.cn.entity.DO.PostCategory
*/
@Mapper
public interface PostCategoryMapper extends BaseMapper<PostCategory> {

    /**
     * 搜索分类
     * @param content 分类名称
     * @return 分类列表
     */
    List<SearchTagOrCategory> searchCategories(String content);

    /**
     * 根据分类名称查询分类
     * @param category 分类名称
     * @return  分类
     */
    PostCategory selectAllByCategory(@Param("category") String category);

    /**
     * 查询所有的分类信息
     */
    List<PostCategory> selectAllCategory();
}




