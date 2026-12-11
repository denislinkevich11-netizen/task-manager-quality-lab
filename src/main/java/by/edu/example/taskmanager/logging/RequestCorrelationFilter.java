package by.edu.example.taskmanager.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/** Добавляет идентификатор корреляции к журналу и HTTP-ответу каждого запроса. */
@Component
public class RequestCorrelationFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String requestId = resolveRequestId(request.getHeader(REQUEST_ID_HEADER));
        MDC.put("requestId", requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            // MDC привязан к потоку: очистка обязательна, иначе значение попадёт в следующий запрос.
            MDC.remove("requestId");
        }
    }

    private String resolveRequestId(String suppliedValue) {
        if (suppliedValue != null && SAFE_REQUEST_ID.matcher(suppliedValue).matches()) {
            return suppliedValue;
        }
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
