package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.AutoColumn;
import org.dromara.autotable.annotation.AutoTable;

/**
 * @TableName tags
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("tags")
@AutoTable(value = "tags", comment = "标签")
public class Tags extends BasePojo {
    /**
     * 标签名称
     */
    @Schema(description = "标签名称")
    @Index(name = "uk_tags_name", type = IndexTypeEnum.UNIQUE)
    @AutoColumn(length = 50, notNull = true, comment = "标签名称")
    private String name;
}
