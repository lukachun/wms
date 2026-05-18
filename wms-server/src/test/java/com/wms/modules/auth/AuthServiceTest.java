package com.wms.modules.auth;

import com.wms.shared.exception.BusinessException;
import com.wms.modules.auth.service.AuthService;
import com.wms.modules.auth.service.JwtService;
import com.wms.modules.system.mapper.SysUserMapper;
import com.wms.modules.system.model.entity.SysUser;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private SysUser user;

    @BeforeEach
    void setUp() {
        user = new SysUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword("$2b$10$encodedpassword");
        user.setRealName("System Admin");
        user.setStatus(1);
    }

    @Test
    void login_success_returns_tokens_and_user_info() {
        when(sysUserMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("admin123", user.getPassword())).thenReturn(true);
        when(jwtService.generateAccessToken(1L, "admin")).thenReturn("access-token");
        when(jwtService.generateRefreshToken(1L, "admin")).thenReturn("refresh-token");
        when(sysUserMapper.selectRoleCodesByUserId(1L)).thenReturn(List.of("ADMIN"));
        when(sysUserMapper.selectPermissionsByUserId(1L)).thenReturn(List.of("sys:user:list"));

        Map<String, Object> result = authService.login("admin", "admin123");

        assertEquals("access-token", result.get("accessToken"));
        assertEquals("refresh-token", result.get("refreshToken"));
        assertEquals("admin", result.get("username"));
        assertEquals("System Admin", result.get("realName"));
        assertEquals(List.of("ADMIN"), result.get("roles"));
        assertEquals(List.of("sys:user:list"), result.get("permissions"));
    }

    @Test
    void login_nonexistent_user_throws_401() {
        when(sysUserMapper.selectOne(any())).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login("nobody", "pass"));
        assertEquals(401, ex.getCode());
    }

    @Test
    void login_wrong_password_throws_401() {
        when(sysUserMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("wrongpass", user.getPassword())).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login("admin", "wrongpass"));
        assertEquals(401, ex.getCode());
    }

    @Test
    void login_disabled_user_throws_403() {
        user.setStatus(0);
        when(sysUserMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("admin123", user.getPassword())).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login("admin", "admin123"));
        assertEquals(403, ex.getCode());
    }

    @Test
    void refreshToken_success() {
        Claims claims = mock(Claims.class);
        when(jwtService.isTokenValid("valid-refresh")).thenReturn(true);
        when(jwtService.parseToken("valid-refresh")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.get("userId", Long.class)).thenReturn(1L);
        when(claims.getSubject()).thenReturn("admin");
        when(jwtService.generateAccessToken(1L, "admin")).thenReturn("new-access-token");

        Map<String, Object> result = authService.refreshToken("valid-refresh");

        assertEquals("new-access-token", result.get("accessToken"));
    }

    @Test
    void refreshToken_expired_throws_401() {
        when(jwtService.isTokenValid("expired-token")).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.refreshToken("expired-token"));
        assertEquals(401, ex.getCode());
    }

    @Test
    void refreshToken_wrong_type_throws_401() {
        Claims claims = mock(Claims.class);
        when(jwtService.isTokenValid("access-token")).thenReturn(true);
        when(jwtService.parseToken("access-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.refreshToken("access-token"));
        assertEquals(401, ex.getCode());
    }
}
