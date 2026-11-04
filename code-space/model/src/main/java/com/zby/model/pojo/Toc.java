package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.AutoColumn;
import org.dromara.autotable.annotation.AutoTable;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * @TableName toc
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("toc")
@AutoTable(value = "toc", comment = "文章目录")
@TableIndex(name = "idx_toc_article_deleted_sort", fields = {"articleId", "deleted", "order"})
public class Toc extends BasePojo {
    /**
     * 关联文章ID
     */
    @Schema(description = "关联文章ID")
    @AutoColumn(notNull = true, comment = "关联文章ID")
    private Integer articleId;

    /**
     * 关联内容块ID
     */
    @Schema(description = "关联内容块ID")
    @AutoColumn(notNull = true, comment = "关联内容块ID")
    private Integer contentBlockId;

    /**
     * 父级目录项ID（支持多级）
     */
    @Schema(description = "父级目录项ID（支持多级）")
    @Index(name = "idx_toc_parent")
    @AutoColumn(comment = "父级目录项ID（支持多级）")
    private Integer parentId;

    /**
     * 目录层级（如1=h2, 2=h3）
     */
    @Schema(description = "目录层级（如1=h2, 2=h3）")
    @AutoColumn(type = MysqlTypeConstant.TINYINT, defaultValue = "0", notNull = true, comment = "目录层级（如1=h2, 2=h3）")
    private Integer depth = 0;

    /**
     * 排序序号
     */
    @Schema(description = "排序序号")
    @TableField("sort_order")
    @AutoColumn(value = "sort_order", defaultValue = "0", notNull = true, comment = "排序序号")
    private Integer order = 0;
}
