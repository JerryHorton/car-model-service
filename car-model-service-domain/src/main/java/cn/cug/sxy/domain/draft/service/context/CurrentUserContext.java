package cn.cug.sxy.domain.draft.service.context;

import lombok.Data;

import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/9/17 16:47
 * @Description 请求上下文
 * @Author jerryhotton
 */

public final class CurrentUserContext {

    private static final ThreadLocal<UserInfo> TL = new ThreadLocal<>();

    private CurrentUserContext() {
    }

    public static void set(UserInfo u) {
        TL.set(u);
    }

    public static UserInfo get() {
        return TL.get();
    }

    public static String username() {
        return Optional.ofNullable(TL.get()).map(UserInfo::getUsername).orElse(null);
    }

    public static String displayName() {
        return Optional.ofNullable(TL.get()).map(UserInfo::getDisplayName).orElse(null);
    }

    public static Long sessionId() {
        return Optional.ofNullable(TL.get()).map(UserInfo::getSessionId).orElse(null);
    }

    public static String scopeId() {
        return Optional.ofNullable(TL.get()).map(UserInfo::getScopeId).orElse(null);
    }

    public static void clear() {
        TL.remove();
    }

    @Data
    public static class UserInfo {
        private final String username;
        private final String displayName;
        private final Long sessionId;
        private final String scopeId;
    }

}
