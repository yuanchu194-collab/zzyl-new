package com.zzyl.nursing.config;

import com.zzyl.nursing.interceptor.MemberTokenInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MemberWebMvcConfig implements WebMvcConfigurer {
    private final MemberTokenInterceptor memberTokenInterceptor;

    public MemberWebMvcConfig(MemberTokenInterceptor memberTokenInterceptor) {
        this.memberTokenInterceptor = memberTokenInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(memberTokenInterceptor)
                .addPathPatterns("/member/**")
                .excludePathPatterns("/member/user/login");
    }
}
