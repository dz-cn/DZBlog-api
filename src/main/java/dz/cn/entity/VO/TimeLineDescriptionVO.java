package dz.cn.entity.VO;

import lombok.Data;

import java.util.Date;

@Data
public class TimeLineDescriptionVO {
    /**
     * id
     */
    private String id;

    /**
     * 文章id
     */
    private String postId;

    /**
     * 时间
     */
    private Date time;

    /**
     * 描述
     */
    private String description;
}
