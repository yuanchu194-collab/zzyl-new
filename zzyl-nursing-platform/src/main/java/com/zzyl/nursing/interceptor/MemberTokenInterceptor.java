package com.zzyl.nursing.interceptor;

import com.zzyl.common.constant.HttpStatus;
import com.zzyl.common.exception.ServiceException;
import com.zzyl.framework.web.service.TokenService;
import com.zzyl.nursing.context.MemberContextHolder;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 从小程序 JWT 中提取家属 ID，供成员接口按本人数据访问。 */
@Component
public class MemberTokenInterceptor implements HandlerInterceptor {
    private final TokenService tokenService;

    public MemberTokenInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        MemberContextHolder.clear();
        String token = request.getHeader("authorization");
        if (!StringUtils.hasText(token)) {
            return true;
        }
        if (token.startsWith("Bearer ")) {
            token = token.substring("Bearer ".length());
        }
        try {
            Claims claims = tokenService.parseToken(token);
            Object userId = claims.get("userId");
            if (userId instanceof Number) {
                MemberContextHolder.setMemberId(((Number) userId).longValue());
            } else if (userId != null) {
                MemberContextHolder.setMemberId(Long.valueOf(String.valueOf(userId)));
            } else {
                throw new ServiceException("登录状态无效", HttpStatus.UNAUTHORIZED);
            }
            return true;
        } catch (ServiceException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ServiceException("登录状态无效", HttpStatus.UNAUTHORIZED);
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception exception) {
        MemberContextHolder.clear();
    }
}
