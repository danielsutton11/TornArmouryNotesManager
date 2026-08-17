package com.dss.armoury.config;

import com.dss.armoury.auth.AuthContextArgumentResolver;
import com.dss.armoury.auth.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AuthContextArgumentResolver authContextArgumentResolver;

    public WebConfig(AuthInterceptor authInterceptor,
                     AuthContextArgumentResolver authContextArgumentResolver) {
        this.authInterceptor = authInterceptor;
        this.authContextArgumentResolver = authContextArgumentResolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor).addPathPatterns("/api/**");
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(authContextArgumentResolver);
    }
}
