package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.dromara.autotable.annotation.AutoColumn;
import org.dromara.autotable.annotation.AutoTable;
import org.dromara.autotable.annotation.TableIndex;

//@AutoTable(comment = "点赞")
@TableName("likes")
@AutoTable(value = "likes", comment = "点赞表")
@TableIndex(name = "idx_likes_user_article_deleted", fields = {"userId", "articleId", "deleted"})
@Data
@Schema(description = "点赞")
public class Likes extends BasePojo {

    @AutoColumn(value = "user_id", notNull = true, comment = "用户id")
    @Schema(description = "用户id")
    private Integer userId;

    @AutoColumn(value = "article_id", notNull = true, comment = "文章id")
    @Schema(description = "文章id")
    private Integer articleId;

}
