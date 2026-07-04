package org.example.tools;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import java.security.Key;
import java.util.Date;

public class JwtTool {
    private static final String SECRET_STR = "my_custom_secret_key_1234567890_abcdefg";
    // 使用固定的字符串生成 Key
    private static final Key KEY = Keys.hmacShaKeyFor(SECRET_STR.getBytes());
    //24小时
//    private static final long EXPIRATION = 10000;
    private static final long EXPIRATION = 166400000;

    public static String generateToken(String username) {
        return Jwts.builder()
                .setSubject(username) // 签发给谁
                .setIssuedAt(new Date()) // 签发时间
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION)) // 过期时间
                .signWith(KEY) // 签名算法和密钥
                .compact();
    }
    public static String validateAndGetUsername(String token) {
        try {
            return Jwts.parserBuilder().setSigningKey(KEY).build()
                    .parseClaimsJws(token).getBody().getSubject();
        } catch (Exception e) {
            return null; // Token 过期或非法
        }
    }
}
