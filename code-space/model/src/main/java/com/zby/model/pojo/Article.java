package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zby.model.enums.StatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.*;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("article")
@AutoTable(value = "article", comment = "文章")
@TableIndexes({
    @TableIndex(name = "idx_article_feed", fields = {"status", "deleted", "createdAt"}),
    @TableIndex(name = "idx_article_author", fields = {"userId", "deleted", "createdAt"}),
    @TableIndex(name = "idx_article_category", fields = {"categoryId", "status", "deleted", "createdAt"})
})
@Schema(description = "文章")
public class Article extends BasePojo {
    @Schema(description = "文章标题")
    @AutoColumn(length = 200, notNull = true, comment = "文章标题")
    private String title;

    @Schema(description = "文章内容")
    @AutoColumn(type = MysqlTypeConstant.LONGTEXT, notNull = true, comment = "文章内容")
    private String content;

    @Schema(description = "文章摘要")
    @AutoColumn(length = 500, comment = "文章摘要")
    private String summary;

    @Schema(description = "文章封面")
    @AutoColumn(length = 1024, comment = "文章封面URL")
    private String coverImage;

    @Schema(description = "文章作者ID")
    @AutoColumn(notNull = true, comment = "文章作者ID")
    private Integer userId;

    @Schema(description = "文章分类ID")
    @AutoColumn(notNull = true, comment = "文章分类ID")
    private Integer categoryId;

    @Schema(description = "文章状态")
    @AutoColumn(type = MysqlTypeConstant.TINYINT, defaultValue = "0", notNull = true,
            comment = "0-草稿，1-已发布，2-已删除，3-未审核，4-已审核")
    private StatusEnum status;

    @Schema(description = "文章浏览数")
    @AutoColumn(defaultValue = "0", notNull = true, comment = "文章浏览数")
    private Integer viewCount;

    @Schema(description = "文章点赞数")
    @AutoColumn(defaultValue = "0", notNull = true, comment = "文章点赞数")
    private Integer likeCount;

    @Schema(description = "文章收藏数")
    @AutoColumn(defaultValue = "0", notNull = true, comment = "文章收藏数")
    private Integer collectCount;

    /**
     * 标签名称列表，仅用于发布/编辑时传入，不落库；由 TagService 同步到 tags / article_tags
     */
    @Schema(description = "标签名称列表（不落库）")
    @TableField(exist = false)
    private List<String> tagNames;
}
