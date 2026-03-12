package dz.cn.entity.DO;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.util.Date;
import lombok.Data;

/**
 * 
 * @TableName post_time_line
 */
@TableName(value ="post_time_line")
@Data
public class PostTimeLine {
    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 文章id
     */
    private Long postId;

    /**
     * 文章内容更新记录
     */
    private String postContentUpdate;

    /**
     * 文章标题更新记录
     */
    private String postTitleUpdate;

    /**
     * 文章分类更新记录
     */
    private String postCategoryUpdate;

    /**
     * 文章标签更新记录
     */
    private String postTagUpdate;

    /**
     * 文章封面更新记录
     */
    private String postCoverUpdate;

    /**
     * 文章摘要更新记录, 0 代表没有更新， 1 代表更新过了
     */
    private Integer postSummaryUpdate;

    /**
     * 文章更新时间
     */
    private Date postTimeUpdate;

    /**
     * 描述
     */
    private String description;

    @Override
    public boolean equals(Object that) {
        if (this == that) {
            return true;
        }
        if (that == null) {
            return false;
        }
        if (getClass() != that.getClass()) {
            return false;
        }
        PostTimeLine other = (PostTimeLine) that;
        return (this.getId() == null ? other.getId() == null : this.getId().equals(other.getId()))
            && (this.getPostId() == null ? other.getPostId() == null : this.getPostId().equals(other.getPostId()))
            && (this.getPostContentUpdate() == null ? other.getPostContentUpdate() == null : this.getPostContentUpdate().equals(other.getPostContentUpdate()))
            && (this.getPostTitleUpdate() == null ? other.getPostTitleUpdate() == null : this.getPostTitleUpdate().equals(other.getPostTitleUpdate()))
            && (this.getPostCategoryUpdate() == null ? other.getPostCategoryUpdate() == null : this.getPostCategoryUpdate().equals(other.getPostCategoryUpdate()))
            && (this.getPostTagUpdate() == null ? other.getPostTagUpdate() == null : this.getPostTagUpdate().equals(other.getPostTagUpdate()))
            && (this.getPostCoverUpdate() == null ? other.getPostCoverUpdate() == null : this.getPostCoverUpdate().equals(other.getPostCoverUpdate()))
            && (this.getPostSummaryUpdate() == null ? other.getPostSummaryUpdate() == null : this.getPostSummaryUpdate().equals(other.getPostSummaryUpdate()))
            && (this.getPostTimeUpdate() == null ? other.getPostTimeUpdate() == null : this.getPostTimeUpdate().equals(other.getPostTimeUpdate()));
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((getId() == null) ? 0 : getId().hashCode());
        result = prime * result + ((getPostId() == null) ? 0 : getPostId().hashCode());
        result = prime * result + ((getPostContentUpdate() == null) ? 0 : getPostContentUpdate().hashCode());
        result = prime * result + ((getPostTitleUpdate() == null) ? 0 : getPostTitleUpdate().hashCode());
        result = prime * result + ((getPostCategoryUpdate() == null) ? 0 : getPostCategoryUpdate().hashCode());
        result = prime * result + ((getPostTagUpdate() == null) ? 0 : getPostTagUpdate().hashCode());
        result = prime * result + ((getPostCoverUpdate() == null) ? 0 : getPostCoverUpdate().hashCode());
        result = prime * result + ((getPostSummaryUpdate() == null) ? 0 : getPostSummaryUpdate().hashCode());
        result = prime * result + ((getPostTimeUpdate() == null) ? 0 : getPostTimeUpdate().hashCode());
        return result;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(getClass().getSimpleName());
        sb.append(" [");
        sb.append("Hash = ").append(hashCode());
        sb.append(", id=").append(id);
        sb.append(", postId=").append(postId);
        sb.append(", postContentUpdate=").append(postContentUpdate);
        sb.append(", postTitleUpdate=").append(postTitleUpdate);
        sb.append(", postCategoryUpdate=").append(postCategoryUpdate);
        sb.append(", postTagUpdate=").append(postTagUpdate);
        sb.append(", postCoverUpdate=").append(postCoverUpdate);
        sb.append(", postSummaryUpdate=").append(postSummaryUpdate);
        sb.append(", postTimeUpdate=").append(postTimeUpdate);
        sb.append("]");
        return sb.toString();
    }
}