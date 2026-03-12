package dz.cn.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import dz.cn.entity.DO.Post;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import dz.cn.entity.VO.GetPostsVO;
import dz.cn.entity.VO.PostByIdVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
* @author dz_cn
* @description 针对表【post】的数据库操作Mapper
* @createDate 2025-11-18 16:53:22
* @Entity dz.cn.entity.DO.Post
*/
@Mapper
public interface PostMapper extends BaseMapper<Post> {

    /**
     * 获取文章列表
     * @param page 页面信息
     * @return 文章列表
     */
    List<GetPostsVO> getPostList(Page<GetPostsVO> page,List<Long> ids);

    /**
     * 根据id获取文章信息
     * @param id 文章id
     * @return 文章信息
     */
    PostByIdVO getPostInfoById(Long id);

    /**
     * 根据id获取文章内容
     * @param id 文章id
     * @return 文章内容
     */
    String getPostContentById(Long id);

    /**
     * 获取文章最大长度
     * @return 文章最大长度
     */
    Long getMaxLen();

    /**
     * 获取文章所有单词数
     * @return 文章所有单词数
     */
    Long getPostAllWorldsCount();
}




