package cn.cug.sxy.infrastructure.web;

import cn.cug.sxy.domain.draft.adapter.port.IUserInfoQueryPort;
import cn.cug.sxy.domain.draft.service.IEditSessionService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * @version 1.0
 * @Date 2025/9/17 16:52
 * @Description 入口过滤器
 * @Author jerryhotton
 */

@Component
public class UserContextFilter extends OncePerRequestFilter {

    @Resource
    private IUserInfoQueryPort userInfoQueryPort;

    @Resource
    IEditSessionService editSessionService;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        try {
            String username = req.getHeader("x-user-name");
            String displayName = userInfoQueryPort.getDisplayName(username);
            String scopeId = req.getHeader("x-scope-id");
            String sessionIdStr = req.getHeader("x-session-id");
            Long sessionId = sessionIdStr != null ? Long.valueOf(sessionIdStr) : editSessionService.findLastActiveSessionId(username);
            if (!editSessionService.isActive(sessionId)) {
                sessionId = editSessionService.reActivateSession(sessionId) ? sessionId : null;
            }
            CurrentUserContext.set(new CurrentUserContext.UserInfo(username, displayName, sessionId, scopeId));
            chain.doFilter(req, res);
        } finally {
            CurrentUserContext.clear();
        }
    }

}
