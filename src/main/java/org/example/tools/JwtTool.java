package org.example.tools;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

public final class JwtTool {
    private static final String SECRET_STR = "my_custom_secret_key_1234567890_abcdefg";
    private static final Key KEY = Keys.hmacShaKeyFor(SECRET_STR.getBytes(StandardCharsets.UTF_8));
    private static final long EXPIRATION = 166400000L;

    private JwtTool() {
    }

    public static String generateToken(String username) {
        return generateToken(username, null);
    }

    // 权限控制：JWT 只保存身份，权限由 JwtFilter 实时从数据库加载。
    public static String generateToken(String username, Integer userId) {
        io.jsonwebtoken.JwtBuilder builder = Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION));
        if (userId != null) {
            builder.claim("userId", userId);
        }
        return builder.signWith(KEY).compact();
    }

    public static Claims parseClaims(String token) {
        return Jwts.parserBuilder().setSigningKey(KEY).build()
                .parseClaimsJws(token).getBody();
    }

    public static String validateAndGetUsername(String token) {
        try {
            return parseClaims(token).getSubject();
        } catch (Exception e) {
            return null;
        }
    }
}
