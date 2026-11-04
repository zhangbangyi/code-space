package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.AutoColumn;
import org.dromara.autotable.annotation.AutoTable;
import org.dromara.autotable.annotation.TableIndex;

/**
 * @TableName article_tags
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("article_tags")
@AutoTable(value = "article_tags", comment = "文章标签关联")
@TableIndex(name = "idx_article_tags_article_tag_deleted", fields = {"articleId", "tagId", "deleted"})
@TableIndex(name = "idx_article_tags_tag_deleted_article", fields = {"tagId", "deleted", "articleId"})
public class ArticleTags extends BasePojo {
    /**
     * 关联文章ID
     */
    @Schema(description = "关联文章ID")
    @AutoColumn(notNull = true, comment = "关联文章ID")
    private Integer articleId;

    /**
     * 关联标签ID
     */
    @Schema(description = "关联标签ID")
    @AutoColumn(notNull = true, comment = "关联标签ID")
    private Integer tagId;
}
