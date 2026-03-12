package dz.cn.entity.DTO;

import lombok.Data;

@Data
public class PushPostDTO {

    /**
     * 帖子id
     */
    private String id;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    private String content;

    /**
     * 摘要
     */
    private String summary;

    /**
     * 分类
     */
    private String category;

    /**
     * 标签
     */
    private String tag;

    /**
     * 封面
     */
    private String cover;
}
