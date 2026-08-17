package com.dss.armoury.config;

import com.dss.armoury.auth.AdminInterceptor;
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
    private final AdminInterceptor adminInterceptor;
    private final AuthContextArgumentResolver authContextArgumentResolver;

    public WebConfig(AuthInterceptor authInterceptor,
                     AdminInterceptor adminInterceptor,
                     AuthContextArgumentResolver authContextArgumentResolver) {
        this.authInterceptor = authInterceptor;
        this.adminInterceptor = adminInterceptor;
        this.authContextArgumentResolver = authContextArgumentResolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Tenant auth for everything except admin.
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/admin/**");
        // Master-key auth for admin/tenant management.
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/api/admin/**");
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(authContextArgumentResolver);
    }
}
