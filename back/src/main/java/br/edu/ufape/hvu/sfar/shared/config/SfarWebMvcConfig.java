package br.edu.ufape.hvu.sfar.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
public class SfarWebMvcConfig implements WebMvcConfigurer {

    private final SfarActiveActorInterceptor activeActorInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(activeActorInterceptor)
                .addPathPatterns("/api/v1/sfar/**")
                .excludePathPatterns(
                        "/api/v1/sfar/farmaceuticos/me",
                        "/api/v1/sfar/farmaceuticos/primeiro-acesso",
                        "/api/v1/sfar/conta/**"
                );
    }
}
