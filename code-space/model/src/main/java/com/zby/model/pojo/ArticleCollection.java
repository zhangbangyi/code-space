package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.AutoColumn;
import org.dromara.autotable.annotation.AutoTable;
import org.dromara.autotable.annotation.TableIndex;

/**
 * 文章收藏（一个用户收藏一篇文章一条记录，取消收藏即逻辑删除）
 *
 * @TableName article_collection
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("article_collection")
@AutoTable(value = "article_collection", comment = "文章收藏")
@TableIndex(name = "idx_collection_user_article_deleted", fields = {"userId", "articleId", "deleted"})
@TableIndex(name = "idx_collection_article_deleted_user", fields = {"articleId", "deleted", "userId"})
@Schema(description = "文章收藏")
public class ArticleCollection extends BasePojo {

    @AutoColumn(value = "user_id", notNull = true, comment = "用户id")
    @Schema(description = "用户id")
    private Integer userId;

    @AutoColumn(value = "article_id", notNull = true, comment = "文章id")
    @Schema(description = "文章id")
    private Integer articleId;

}
