package dz.cn.entity.VO;

import dz.cn.entity.DO.Post;
import lombok.Data;

@Data
public class PostEditorVO {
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

    public PostEditorVO(Post post, PostByIdVO postByIdVO) {
        if(post == null) return;
        this.id = post.getId();
        this.title = post.getTitle();
        this.content = post.getContent();
        this.summary = post.getSummary();
        this.cover = post.getCover();
        this.category = postByIdVO.getCategory();
        this.tag = postByIdVO.getTag();
    }
}
