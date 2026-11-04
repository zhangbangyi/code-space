package com.zby.security;

import com.zby.common.minio.MinioFuntion;
import com.zby.mapper.UserInfoMapper;
import com.zby.mapper.UserMapper;
import com.zby.model.enums.RoleEnum;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.model.pojo.User;
import com.zby.model.pojo.UserInfo;
import com.zby.service.imp.UserInfoServiceImp;
import com.zby.vo.UserInfoVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserInfoCrudTests {
    private final UserInfoMapper userInfoMapper = mock(UserInfoMapper.class);
    private final UserMapper userMapper = mock(UserMapper.class);
    private final MinioFuntion minioFuntion = mock(MinioFuntion.class);
    private UserInfoServiceImp service;

    @BeforeEach
    void setUp() {
        service = new UserInfoServiceImp();
        ReflectionTestUtils.setField(service, "userInfoMapper", userInfoMapper);
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "minioFuntion", minioFuntion);
        User user = new User();
        user.setId(1);
        when(userMapper.selectById(1)).thenReturn(user);
        when(userMapper.updateUser(any(User.class))).thenReturn(1);
        when(userMapper.clearUserProfile(1)).thenReturn(1);
        when(userInfoMapper.insertUserInfo(any(UserInfo.class))).thenReturn(1);
        when(userInfoMapper.updateUserInfo(any(UserInfo.class))).thenReturn(1);
        when(userInfoMapper.clearUserInfo(1)).thenReturn(1);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new BlogUserDetails(1, "user-1", "password", RoleEnum.USER), null,
                new BlogUserDetails(1, "user-1", "password", RoleEnum.USER).getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void firstSaveCreatesMissingProfileAndUsesAuthenticatedUser() {
        UserInfoVo input = new UserInfoVo();
        input.setUserId(99);
        input.setAuthorName("  Alice  ");
        input.setEmail("alice@example.com");
        when(userInfoMapper.selectByUserId(1)).thenReturn(null);

        service.updateUserInfo(input);

        verify(userInfoMapper).insertUserInfo(argThat(value -> value.getUserId() == 1
                && "Alice".equals(value.getUserId() == 1 ? input.getAuthorName() : "")));
        verify(userMapper).updateUser(argThat(value -> value.getId() == 1 && "Alice".equals(value.getAuthorName())));
    }

    @Test
    void updateAllowsClearingOptionalFields() {
        UserInfo existing = new UserInfo();
        existing.setUserId(1);
        when(userInfoMapper.selectByUserId(1)).thenReturn(existing);
        UserInfoVo input = new UserInfoVo();
        input.setAuthorName("Alice");
        input.setEmail("   ");
        input.setPhone("   ");
        input.setLocation("   ");

        service.updateUserInfo(input);

        verify(userMapper).updateUser(argThat(value -> value.getEmail() == null && value.getAvatar() == null));
        verify(userInfoMapper).updateUserInfo(argThat(value -> value.getPhone() == null
                && value.getLocation() == null));
    }

    @Test
    void invalidPhoneIsRejectedBeforePersistence() {
        UserInfoVo input = new UserInfoVo();
        input.setAuthorName("Alice");
        input.setPhone("123");

        assertThrows(IllegalArgumentException.class, () -> service.updateUserInfo(input));
        verifyNoInteractions(userInfoMapper, minioFuntion);
    }

    @Test
    void clearRemovesProfileFieldsButKeepsTheAccount() {
        service.clearUserInfo();

        verify(userMapper).clearUserProfile(1);
        verify(userInfoMapper).clearUserInfo(1);
    }
}
