package com.example.meteapp;

import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configurazione Spring MVC.
 *
 * <p>Registra il {@link RateLimitInterceptor} sulla catena degli interceptor
 * in modo che venga eseguito prima di ogni richiesta verso {@code /api/**}.
 *
 * <p>I file statici ({@code /}, {@code /index.html}) non rientrano nel pattern
 * {@code /api/**} e non sono soggetti al rate limiting.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @NonNull
    private final RateLimitInterceptor rateLimitInterceptor;

    public WebConfig(@NonNull RateLimitInterceptor rateLimitInterceptor) {
        this.rateLimitInterceptor = rateLimitInterceptor;
    }

    @Override
    public void addInterceptors(@NonNull InterceptorRegistry registry) {
        // Il rate limiter si applica solo agli endpoint REST, non ai file statici.
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**");
    }
}
