package com.zby.service.imp;

import com.zby.common.minio.MinioFuntion;
import com.zby.mapper.UserInfoMapper;
import com.zby.mapper.UserMapper;
import com.zby.model.pojo.User;
import com.zby.model.pojo.UserInfo;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.service.UserInfoService;
import com.zby.vo.UserInfoVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author wuyanzhu
 */
@Slf4j
@Service
public class UserInfoServiceImp implements UserInfoService {
    @Autowired
    private UserInfoMapper userInfoMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private MinioFuntion minioFuntion;
    private static final String TEMPORARY_AVATAR_PATH = "/temporary-files/";


    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void updateUserInfo(UserInfoVo userInfo) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof BlogUserDetails currentUser)) {
            throw new IllegalStateException("用户未登录");
        }
        if (userInfo == null) {
            throw new IllegalArgumentException("Invalid userInfo");
        }
        userInfo.setUserId(currentUser.getUserId());
        log.info("开始更新用户信息，用户ID：{}", userInfo.getUserId());
        validate(userInfo);
        // 在更新前添加校验
        if (userMapper.selectById(userInfo.getUserId()) == null) {
            log.error("尝试更新不存在的用户，用户ID：{}", userInfo.getUserId());
            throw new IllegalArgumentException("用户不存在");
        }
        // 接收旧的图片地址
        String oldAvatar = trimToNull(userInfo.getAvatar());
        userInfo.setAvatar(oldAvatar);
        // 查找临时图片并复制到图片存储桶
        try {
            if (oldAvatar != null && oldAvatar.contains(TEMPORARY_AVATAR_PATH)) {
                String newAvatarPath = oldAvatar.substring(oldAvatar.indexOf(TEMPORARY_AVATAR_PATH)
                        + TEMPORARY_AVATAR_PATH.length());

                String imgUrl = minioFuntion.transferBetweenBuckets("temporary",
                        "avatar",
                        newAvatarPath);
                System.out.println(imgUrl);
                if (imgUrl == null) {
                    log.error("临时图片不存在，用户ID：{}", userInfo.getUserId());
                    throw new RuntimeException("临时图片不存在");
                }
                userInfo.setAvatar(imgUrl);
                minioFuntion.deleteFile(newAvatarPath);
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        User user = new User();
        user.setId(userInfo.getUserId());
        user.setAuthorName(userInfo.getAuthorName());
        user.setEmail(userInfo.getEmail());
        user.setAvatar(userInfo.getAvatar());
        UserInfo userInfoEntity = new UserInfo();
        BeanUtils.copyProperties(userInfo, userInfoEntity);


        int userUpdateCount = userMapper.updateUser(user);
        UserInfo existing = userInfoMapper.selectByUserId(userInfo.getUserId());
        int userInfoUpdateCount = existing == null
                ? userInfoMapper.insertUserInfo(userInfoEntity)
                : userInfoMapper.updateUserInfo(userInfoEntity);

        if (userUpdateCount == 0 || userInfoUpdateCount == 0) {
            log.error("用户信息更新失败，用户ID：{}", userInfo.getUserId());

            throw new RuntimeException("用户信息更新失败");
        }
        log.info("用户信息更新成功，用户ID：{}", userInfo.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearUserInfo() {
        BlogUserDetails currentUser = currentUser();
        if (userMapper.clearUserProfile(currentUser.getUserId()) == 0) {
            throw new IllegalArgumentException("用户不存在");
        }
        userInfoMapper.clearUserInfo(currentUser.getUserId());
    }

    @Override
    public UserInfoVo selectUserInfo() {

        // 从 Spring Security 上下文获取当前认证用户
        BlogUserDetails currentUser = currentUser();
        return userInfoMapper.selectUserInfo(currentUser.getUserId());
    }

    private BlogUserDetails currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof BlogUserDetails currentUser)) {
            throw new IllegalStateException("用户未登录");
        }
        return currentUser;
    }

    private void validate(UserInfoVo userInfo) {
        if (userInfo.getAuthorName() == null || userInfo.getAuthorName().trim().isEmpty()) {
            throw new IllegalArgumentException("昵称不能为空");
        }
        if (userInfo.getAuthorName().trim().length() > 50) {
            throw new IllegalArgumentException("昵称长度不能超过50个字符");
        }
        if (userInfo.getEmail() != null && !userInfo.getEmail().trim().isEmpty()
                && !userInfo.getEmail().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("邮箱格式不正确");
        }
        if (userInfo.getPhone() != null && !userInfo.getPhone().trim().isEmpty()
                && !userInfo.getPhone().matches("^1[3-9]\\d{9}$")) {
            throw new IllegalArgumentException("手机号格式不正确");
        }
        if (userInfo.getIntroduce() != null && userInfo.getIntroduce().length() > 255) {
            throw new IllegalArgumentException("个人介绍不能超过255个字符");
        }
        userInfo.setAuthorName(userInfo.getAuthorName().trim());
        userInfo.setEmail(trimToNull(userInfo.getEmail()));
        userInfo.setPhone(trimToNull(userInfo.getPhone()));
        userInfo.setLocation(trimToNull(userInfo.getLocation()));
        userInfo.setSocialMedia(trimToNull(userInfo.getSocialMedia()));
        userInfo.setIntroduce(trimToNull(userInfo.getIntroduce()));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }


}
