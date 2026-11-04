package com.zby.vo;

import com.zby.model.pojo.UserInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author wuyanzhu
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "用户详情视图")
public class UserInfoVo extends UserInfo {
    @Schema(description = "登录用户名")
    private String username;

    @Schema(description = "作者名")
    private String authorName;

    @Schema(description = "作者头像")
    private String avatar;

    @Schema(description = "作者邮箱")
    private String email;
}
