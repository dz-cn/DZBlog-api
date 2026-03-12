package dz.cn.entity.VO;

import lombok.Data;

import java.util.Date;

@Data
public class GetPostsVO {

    /**
     * 文章id
     */
    private String id;

    /**
     * 标题
     */
    private String title;

    /**
     * 发布时间
     */
    private Date publishTime;

    /**
     * 摘要
     */
    private String summary;

    /**
     * 封面
     */
    private String cover;

    /**
     * 分类
     */
    private String category;

    /**
     * 标签
     */
    private String tag;
}
