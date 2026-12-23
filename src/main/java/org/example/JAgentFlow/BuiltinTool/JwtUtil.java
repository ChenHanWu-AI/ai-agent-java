package org.example.JAgentFlow.BuiltinTool;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.util.Date;
import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtUtil {

    // 密钥（从配置文件读取）
    private String secret;

    // 缓存生成的密钥对象
    private javax.crypto.SecretKey key = null;

    // 过期时间（毫秒，从配置文件读取）
    private long expiration;

    // 请求头名称（从配置文件读取）
    private String header;

    // 令牌前缀（从配置文件读取）
    private String tokenPrefix;

    // Setter方法（用于从配置文件注入值）
    public void setSecret(String secret) {
        this.secret = secret;
        // 初始化密钥
        ensureKeyInitialized();
    }

    public void setExpiration(long expiration) {
        this.expiration = expiration;
    }

    public void setHeader(String header) {
        this.header = header;
    }

    public void setTokenPrefix(String tokenPrefix) {
        this.tokenPrefix = tokenPrefix;
    }

    // Getter方法
    public String getSecret() {
        return secret;
    }

    public long getExpiration() {
        return expiration;
    }

    public String getHeader() {
        return header;
    }

    public String getTokenPrefix() {
        return tokenPrefix;
    }

    /**
     * 将任意长度的字符串转换为符合HS512要求的512位密钥
     */
    private javax.crypto.SecretKey createSecretKey() {
        try {
            // 使用SHA-512哈希确保512位（64字节）输出
            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            byte[] keyBytes = digest.digest(secret.getBytes(StandardCharsets.UTF_8));

            // 使用HMAC-SHA512算法创建SecretKey
            return new SecretKeySpec(keyBytes, "HmacSHA512");
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-512算法不可用", e);
        }
    }

    /**
     * 确保密钥已初始化
     */
    private void ensureKeyInitialized() {
        if (key == null && secret != null) {
            key = createSecretKey();
        }
    }

    /**
     * 获取密钥，如果未初始化则进行初始化
     */
    private javax.crypto.SecretKey getKey() {
        if (key == null) {
            ensureKeyInitialized();
        }
        return key;
    }

    /**
     * 生成token
     */
    public String generateToken(String username) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .setSubject(username)                 // 主题（用户名）
                .setIssuedAt(now)                      // 签发时间
                .setExpiration(expiryDate)             // 过期时间
                .signWith(getKey()) // 使用安全密钥签名
                .compact();
    }

    /**
     * 从token中获取用户名
     */
    public String getUsernameFromToken(String token) {
        // 移除Bearer前缀（如果有）
        String jwtToken = token;
        if (token != null && token.startsWith("Bearer ")) {
            jwtToken = token.substring(7);
        }

        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getKey())
                .build()
                .parseClaimsJws(jwtToken)
                .getBody();
        return claims.getSubject();
    }

    /**
     * 验证token是否有效
     */
    public boolean validateToken(String token) {
        try {
            // 移除Bearer前缀（如果有）
            String jwtToken = token;
            if (token != null && token.startsWith("Bearer ")) {
                jwtToken = token.substring(7);
            }

            Jwts.parserBuilder()
                    .setSigningKey(getKey())
                    .build()
                    .parseClaimsJws(jwtToken);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}