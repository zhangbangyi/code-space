package com.zby.model.vo;

import com.zby.model.pojo.Comment;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class CommentVo extends Comment {
    @Schema(description = "作者名")
    private String authorName;
    @Schema(description = "头像")
    private String avatar;
}
