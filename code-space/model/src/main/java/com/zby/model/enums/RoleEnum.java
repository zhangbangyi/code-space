package com.zby.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum RoleEnum implements BaseEnum {
    USER(0, "普通用户"),
    ADMIN(1, "管理员");

    @EnumValue
    private final Integer code;

    private final String name;

    /**
     * 返回 Spring Security 可识别的角色字符串（带 ROLE_ 前缀）
     */
    public String getAuthority() {
        // USER → ROLE_USER, ADMIN → ROLE_ADMIN
        return "ROLE_" + this.name();
    }
}
