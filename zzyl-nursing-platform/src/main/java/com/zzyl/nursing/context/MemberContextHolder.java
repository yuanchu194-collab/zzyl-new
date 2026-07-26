package com.zzyl.nursing.context;

import com.zzyl.common.constant.HttpStatus;
import com.zzyl.common.exception.ServiceException;

/** 小程序家属身份上下文，不创建后台 LoginUser。 */
public final class MemberContextHolder {
    private static final ThreadLocal<Long> MEMBER_ID_HOLDER = new ThreadLocal<>();

    private MemberContextHolder() {
    }

    public static void setMemberId(Long memberId) {
        MEMBER_ID_HOLDER.set(memberId);
    }

    public static Long getRequiredMemberId() {
        Long memberId = MEMBER_ID_HOLDER.get();
        if (memberId == null) {
            throw new ServiceException("请先登录", HttpStatus.UNAUTHORIZED);
        }
        return memberId;
    }

    public static void clear() {
        MEMBER_ID_HOLDER.remove();
    }
}
