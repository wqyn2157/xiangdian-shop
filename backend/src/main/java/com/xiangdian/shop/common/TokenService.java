package com.xiangdian.shop.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

@Component
public class TokenService {

    private static final long TTL_SECONDS = 7L * 24 * 3600;
    private final byte[] secretBytes;

    public TokenService(@Value("${app.auth.secret:xiangdian-shop-jwt-secret-2026-key}") String secret) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String createToken(Long userId, String role) {
        long exp = Instant.now().getEpochSecond() + TTL_SECONDS;
        String payload = userId + ":" + role + ":" + exp;
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String signature = sign(encodedPayload);
        return encodedPayload + "." + signature;
    }

    public TokenClaims verify(String token) {
        if (token == null || !token.contains(".")) {
            throw BizException.unauthorized("INVALID_TOKEN", "登录凭证无效，请重新登录");
        }
        String[] parts = token.split("\\.", 2);
        String expectedSig = sign(parts[0]);
        if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[1].getBytes(StandardCharsets.UTF_8))) {
            throw BizException.unauthorized("INVALID_TOKEN", "登录签名校验失败，请重新登录");
        }
        String decoded;
        try {
            decoded = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw BizException.unauthorized("INVALID_TOKEN", "登录凭证格式错误");
        }
        String[] fields = decoded.split(":");
        if (fields.length != 3) {
            throw BizException.unauthorized("INVALID_TOKEN", "登录凭证数据损坏");
        }
        long userId = Long.parseLong(fields[0]);
        String role = fields[1];
        long exp = Long.parseLong(fields[2]);
        if (Instant.now().getEpochSecond() > exp) {
            throw BizException.unauthorized("TOKEN_EXPIRED", "登录已过期，请重新登录");
        }
        return new TokenClaims(userId, role);
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC signing failed", ex);
        }
    }

    public record TokenClaims(Long userId, String role) {
    }
}
