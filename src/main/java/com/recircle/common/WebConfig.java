package com.recircle.common;

import com.recircle.user.CallerResolver;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final CallerResolver callerResolver;
    private final AdminLock adminLock;
    private final String[] origins;

    WebConfig(CallerResolver callerResolver, AdminLock adminLock, @Value("${recircle.cors-origins}") String[] origins) {
        this.callerResolver = callerResolver;
        this.adminLock = adminLock;
        this.origins = origins;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(callerResolver);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminLock).addPathPatterns("/admin/**", "/demo/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**").allowedOrigins(origins).allowedMethods("GET", "POST", "PATCH", "DELETE");
    }
}
