package com.zby.service;

import com.zby.model.pojo.User;
import com.zby.model.vo.LoginUser;

public interface UserService {
    String login(LoginUser loginUser);

    void register(User user);

    String refreshToken(String refreshToken);

    User findByUsername(String username);
}
