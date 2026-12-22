package com.jarion.common.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.concurrent.TimeUnit;

@Configuration
@Slf4j
public class ApiLoggingConfig implements WebMvcConfigurer {
    private static final String START = ApiLoggingConfig.class.getName() + ".start";

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ApiLogInterceptor())
                .addPathPatterns("/api/**")
                .order(Integer.MIN_VALUE);
    }

    private static final class ApiLogInterceptor implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            request.setAttribute(START, System.nanoTime());
            return true;
        }

        @Override
        public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                    Object handler, Exception ex) {
            if (!(handler instanceof HandlerMethod method) || !(request.getAttribute(START) instanceof Long start)) {
                return;
            }
            // 요청 URL, 본문, 세션 값 대신 서버가 정의한 메서드 이름만 사용한다.
            String operation = method.getBeanType().getSimpleName() + "." + method.getMethod().getName();
            long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            int status = response.getStatus();
            if (ex != null) {
                log.error("api.failed operation={} exception={} elapsedMs={}", operation, ex.getClass().getName(), elapsed);
            } else if (status >= 500) {
                log.error("api.failed operation={} status={} elapsedMs={}", operation, status, elapsed);
            } else if (status == 401 && "checkSession".equals(method.getMethod().getName())) {
                log.debug("api.anonymous operation={} elapsedMs={}", operation, elapsed);
            } else if (status >= 400) {
                log.warn("api.rejected operation={} status={} elapsedMs={}", operation, status, elapsed);
            } else {
                log.debug("api.completed operation={} status={} elapsedMs={}", operation, status, elapsed);
            }
        }
    }
}
