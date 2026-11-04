package com.zby.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author wuyanzhu
 */
@Data
@Schema(description = "标签视图")
public class TagVo {
    @Schema(description = "标签ID")
    private Integer id;

    @Schema(description = "标签名称")
    private String name;

    @Schema(description = "关联的已发布文章数")
    private Integer articleCount;
}
