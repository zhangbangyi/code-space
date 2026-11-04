package com.zby.security;

import com.zby.common.utils.JwtUtils;
import com.zby.common.exception.BlogException;
import com.zby.mapper.UserMapper;
import com.zby.mapper.UserInfoMapper;
import com.zby.model.enums.RoleEnum;
import com.zby.model.pojo.User;
import com.zby.service.imp.UserServiceimp;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TokenAndRegistrationTests {
    @Test
    void tokenUsesConfiguredLifetimeAndSignedClaimsParser() {
        JwtUtils jwtUtils = new JwtUtils("a-test-key-at-least-thirty-two-bytes-long", 7);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);
        ReflectionTestUtils.setField(jwtUtils, "stringRedisTemplate", redisTemplate);
        long startedAt = System.currentTimeMillis();
        String token = jwtUtils.createToken("1");
        long lifetime = jwtUtils.parseToken(token).getExpiration().getTime() - startedAt;
        assertTrue(lifetime >= 419000 && lifetime <= 421000);
        assertEquals("1", jwtUtils.expiredToken(token).get("id"));
        assertThrows(BlogException.class, () -> jwtUtils.createLongTermToken(token));
    }

    @Test
    void publicRegistrationCannotGrantAdminRoleOrChooseUserId() {
        UserServiceimp service = new UserServiceimp();
        UserMapper userMapper = mock(UserMapper.class);
        UserInfoMapper userInfoMapper = mock(UserInfoMapper.class);
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "userInfoMapper", userInfoMapper);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User inserted = invocation.getArgument(0);
            assertNull(inserted.getId());
            assertEquals(RoleEnum.USER, inserted.getRole());
            inserted.setId(5);
            return 1;
        });
        User input = new User();
        input.setUsername("new-user");
        input.setPassword("test-password");
        input.setId(99);
        input.setRole(RoleEnum.ADMIN);
        service.register(input);
        verify(userMapper).insert(any(User.class));
        assertEquals(RoleEnum.USER, input.getRole());
        assertNotEquals("test-password", input.getPassword());
    }
}
