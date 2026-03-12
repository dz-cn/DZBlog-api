package dz.cn.entity.VO;

import lombok.Data;

import java.util.Date;

@Data
public class PostByIdVO {
    /**
     * 文章id
     */
    private Long id;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    private String content;

    /**
     * 发布时间
     */
    private Date publishTime;

    /**
     * 最后一次更新时间
     */
    private Date updateTime;


    /**
     * 分类
     */
    private String category;

    /**
     * 标签
     */
    private String tag;

    /**
     * 访问量
     */
    private Long viewCount;

    /**
     * 字数
     */
    private Long wordCount;
}
