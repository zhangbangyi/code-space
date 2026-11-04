package com.zby.service;

import com.zby.model.enums.RoleEnum;
import org.springframework.stereotype.Service;

@Service("roleService")
public class RoleService {

    /**
     * 将 RoleEnum 转为 Spring Security 可识别的角色字符串
     */
    public String toAuthority(RoleEnum role) {
        if (role == RoleEnum.ADMIN) {
            return "ROLE_ADMIN";
        } else {
            return "ROLE_USER";
        }
    }

    /**
     * 判断是否是管理员
     */
    public boolean isAdmin(RoleEnum role) {
        return role == RoleEnum.ADMIN;
    }
}