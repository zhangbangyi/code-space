package com.zby.service;

import com.zby.vo.UserInfoVo;


public interface UserInfoService {

    void updateUserInfo(UserInfoVo userInfo);

    void clearUserInfo();

    UserInfoVo selectUserInfo();
}
