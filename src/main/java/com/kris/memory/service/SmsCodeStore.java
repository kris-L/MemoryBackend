package com.kris.memory.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 短信验证码内存存储
 *
 * 功能：
 * - 保存手机号 -> 验证码 映射，带 5 分钟 TTL
 * - 同一手机号 60 秒内只允许发一次（频率限制）
 * - 验证码一次性使用，校验成功后立即作废
 *
 * 注意：当前用内存存储，应用重启会丢失。多实例部署时建议换 Redis。
 */
@Component
public class SmsCodeStore {

    /** 验证码有效期：5 分钟 */
    private static final long CODE_TTL_MS = 5 * 60 * 1000L;

    /** 发送频率限制：60 秒 */
    private static final long RATE_LIMIT_MS = 60 * 1000L;

    private final ConcurrentHashMap<String, CodeEntry> store = new ConcurrentHashMap<>();

    /**
     * 保存验证码（受频率限制）
     */
    public SaveResult save(String phone, String code) {
        long now = System.currentTimeMillis();
        CodeEntry existing = store.get(phone);
        if (existing != null && now - existing.sentAt < RATE_LIMIT_MS) {
            long retryAfter = RATE_LIMIT_MS - (now - existing.sentAt);
            return SaveResult.rateLimited(retryAfter);
        }
        CodeEntry entry = new CodeEntry();
        entry.code = code;
        entry.sentAt = now;
        entry.expireAt = now + CODE_TTL_MS;
        store.put(phone, entry);
        cleanupExpired(now);
        return SaveResult.ok();
    }

    /**
     * 校验验证码。成功后立即从存储中移除，防止重放
     */
    public boolean verify(String phone, String code) {
        if (phone == null || code == null) {
            return false;
        }
        CodeEntry entry = store.get(phone);
        if (entry == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now > entry.expireAt) {
            store.remove(phone);
            return false;
        }
        if (!entry.code.equals(code)) {
            return false;
        }
        store.remove(phone);
        return true;
    }

    /**
     * 顺手清理过期项，避免 Map 无限增长
     */
    private void cleanupExpired(long now) {
        store.entrySet().removeIf(e -> e.getValue().expireAt < now);
    }

    private static class CodeEntry {
        String code;
        long sentAt;
        long expireAt;
    }

    /**
     * 保存结果
     */
    public static class SaveResult {
        private final boolean success;
        private final long retryAfterMs;

        private SaveResult(boolean success, long retryAfterMs) {
            this.success = success;
            this.retryAfterMs = retryAfterMs;
        }

        public static SaveResult ok() {
            return new SaveResult(true, 0L);
        }

        public static SaveResult rateLimited(long retryAfterMs) {
            return new SaveResult(false, retryAfterMs);
        }

        public boolean isSuccess() {
            return success;
        }

        public long getRetryAfterMs() {
            return retryAfterMs;
        }

        public long getRetryAfterSeconds() {
            return (retryAfterMs + 999) / 1000;
        }
    }
}
