package com.hotel.common.config;

import com.hotel.common.security.PrivateResponseInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApiWebConfiguration implements WebMvcConfigurer {
    @Bean
    public PrivateResponseInterceptor privateResponseInterceptor() {
        return new PrivateResponseInterceptor();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(privateResponseInterceptor())
            .addPathPatterns("/api/auth/**", "/api/bookings/**", "/api/notifications/**", "/api/rooms/admin/**");
    }
}
