package com.away.core.config;

import com.away.core.auth.MenuRolInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String allowedOrigins;
    private final MenuRolInterceptor menuRol;

    public WebConfig(@Value("${app.cors.allowed-origins}") String allowedOrigins, MenuRolInterceptor menuRol) {
        this.allowedOrigins = allowedOrigins;
        this.menuRol = menuRol;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins.split(","))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowCredentials(true);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(menuRol).addPathPatterns("/api/**");
    }
}
