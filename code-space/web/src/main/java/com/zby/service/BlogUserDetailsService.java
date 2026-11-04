package com.zby.service;

import com.zby.model.pojo.BlogUserDetails;
import com.zby.model.pojo.User;
import com.zby.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class BlogUserDetailsService implements UserDetailsService {

    @Autowired
    private UserService userService;
    @Autowired
    private UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userService.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        return new BlogUserDetails(user.getId(), user.getUsername(), user.getPassword(), user.getRole());
    }

    public BlogUserDetails loadUserById(String id) {
        User user = userMapper.selectById(Integer.valueOf(id));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        return new BlogUserDetails(user.getId(), user.getUsername(), user.getPassword(), user.getRole());
    }
}
