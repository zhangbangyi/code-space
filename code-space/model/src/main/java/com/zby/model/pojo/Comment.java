package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zby.model.vo.CommentVo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.*;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("comment")
@AutoTable(value = "comment", comment = "评论")
@TableIndexes({
        @TableIndex(name = "idx_comment_article", fields = {"articleId", "deleted", "createdAt"}),
        @TableIndex(name = "idx_comment_parent", fields = {"parentId", "deleted", "createdAt"}),
        @TableIndex(name = "idx_comment_user", fields = {"userId", "deleted", "createdAt"})
})
@Schema(description = "评论")
public class Comment extends BasePojo {
    @Schema(description = "评论内容")
    @AutoColumn(type = MysqlTypeConstant.TEXT, notNull = true, comment = "评论内容")
    private String content;

    @Schema(description = "文章ID")
    @AutoColumn(notNull = true, comment = "评论文章ID")
    private Integer articleId;

    @Schema(description = "用户ID")
    @AutoColumn(comment = "评论用户ID，允许历史匿名评论")
    private Integer userId;

    @Schema(description = "父评论ID")
    @AutoColumn(comment = "父评论ID，根评论为空")
    private Integer parentId;

    @Schema(description = "子评论")
    @TableField(exist = false)
    @Ignore
    private List<CommentVo> children;
}
