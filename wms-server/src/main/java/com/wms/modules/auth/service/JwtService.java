package com.wms.modules.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expire}")
    private Long accessTokenExpire;

    @Value("${jwt.refresh-token-expire}")
    private Long refreshTokenExpire;

    public String generateAccessToken(Long userId, String username) {
        Date now = new Date();
        Date expire = new Date(now.getTime() + accessTokenExpire * 1000);

        return Jwts.builder()
            .subject(username)
            .claim("userId", userId)
            .claim("type", "access")
            .issuedAt(now)
            .expiration(expire)
            .signWith(getSecretKey())
            .compact();
    }

    public String generateRefreshToken(Long userId, String username) {
        Date now = new Date();
        Date expire = new Date(now.getTime() + refreshTokenExpire * 1000);

        return Jwts.builder()
            .subject(username)
            .claim("userId", userId)
            .claim("type", "refresh")
            .issuedAt(now)
            .expiration(expire)
            .signWith(getSecretKey())
            .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
            .verifyWith(getSecretKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public boolean isTokenValid(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
