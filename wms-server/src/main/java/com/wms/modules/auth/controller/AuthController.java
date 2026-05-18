package com.wms.modules.auth.controller;

import com.wms.shared.result.R;
import com.wms.modules.auth.service.AuthService;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public R<Map<String, Object>> login(@Validated @RequestBody LoginRequest request) {
        return R.success(authService.login(request.getUsername(), request.getPassword()));
    }

    @PostMapping("/refresh")
    public R<Map<String, Object>> refresh(@Validated @RequestBody RefreshRequest request) {
        return R.success(authService.refreshToken(request.getRefreshToken()));
    }

    @Data
    public static class LoginRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
    }

    @Data
    public static class RefreshRequest {
        @NotBlank(message = "refreshToken不能为空")
        private String refreshToken;
    }
}
