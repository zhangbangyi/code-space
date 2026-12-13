package com.zby.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "文章分类视图")
public class CategoryVo {
    private Integer id;
    private String name;
    private String description;
    private Integer articleCount;
}
