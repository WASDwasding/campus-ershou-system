package com.campus.ershou.common.util;

public final class RedisKeys {

    public static final String PREFIX = "campus:";

    private RedisKeys() {
    }

    public static String pendingRegister(String email) {
        return PREFIX + "reg:pending:" + email;
    }

    public static String setupToken(String token) {
        return PREFIX + "reg:setup:" + token;
    }

    public static String jwtDeny(String jti) {
        return PREFIX + "jwt:deny:" + jti;
    }

    public static String tokenVer(long userId) {
        return PREFIX + "user:tokenver:" + userId;
    }

    public static String rateLimit(String rule, String id, String window) {
        return PREFIX + "rl:" + rule + ":" + id + ":" + window;
    }

    public static String sendCooldown(String email) {
        return PREFIX + "rl:send-code:" + email;
    }

    public static String loginFail(String studentNoHash) {
        return PREFIX + "rl:login-fail:" + studentNoHash;
    }

    public static String loginLock(String studentNoHash) {
        return PREFIX + "rl:login-lock:" + studentNoHash;
    }

    public static String adminLoginFail(String username) {
        return PREFIX + "rl:admin-login-fail:" + username;
    }

    public static String adminLoginLock(String username) {
        return PREFIX + "rl:admin-login-lock:" + username;
    }

    public static String goodsDailyViews(long goodsId, String day) {
        return PREFIX + "goods:view:" + goodsId + ":" + day;
    }

    public static String history(long userId) {
        return PREFIX + "history:" + userId;
    }

    public static String goodsLock(long goodsId) {
        return PREFIX + "lock:goods:" + goodsId;
    }

    public static String idempotency(long userId, String key) {
        return PREFIX + "idem:" + userId + ":" + key;
    }

    public static String payNonce(String nonce) {
        return PREFIX + "pay:nonce:" + nonce;
    }

    public static String orderTimeouts(long userId) {
        return PREFIX + "order:timeouts:" + userId;
    }

    public static String aiDraft(long userId, String draftId) {
        return PREFIX + "ai:draft:" + userId + ":" + draftId;
    }

    public static String aiQuote(String token) {
        return PREFIX + "ai:quote:" + token;
    }

    public static String aiDraftCount(long userId, String day) {
        return PREFIX + "ai:draft:count:" + userId + ":" + day;
    }

    public static String aiQuoteCount(long userId, String day) {
        return PREFIX + "ai:quote:count:" + userId + ":" + day;
    }

    public static String bookAssessCount(long userId, String day) {
        return PREFIX + "book:assess:count:" + userId + ":" + day;
    }
}
