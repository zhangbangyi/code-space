package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zby.model.enums.RoleEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.AutoColumn;
import org.dromara.autotable.annotation.AutoTable;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * @author wuyanzhu
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("user")
@AutoTable(value = "user", comment = "用户")
@Schema(description = "用户")
public class User extends BasePojo {
    @Schema(description = "用户名")
    @Index(name = "uk_user_username", type = IndexTypeEnum.UNIQUE)
    @AutoColumn(length = 50, notNull = true, comment = "用户名")
    private String username;

    @Schema(description = "密码")
    @AutoColumn(length = 255, notNull = true, comment = "密码哈希")
    private String password;

    @Schema(description = "作者昵称")
    @AutoColumn(length = 255, comment = "作者昵称")
    private String authorName;

    @Schema(description = "邮箱")
    @AutoColumn(length = 100, comment = "邮箱")
    private String email;

    @Schema(description = "角色")
    @AutoColumn(type = "tinyint", defaultValue = "0", notNull = true, comment = "角色：0-普通用户，1-管理员")
    private RoleEnum role;

    @Schema(description = "头像")
    @AutoColumn(length = 1024, comment = "头像URL")
    private String avatar;
}
