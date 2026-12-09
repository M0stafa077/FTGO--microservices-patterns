package com.ftgo.orderservice.observability;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 1)
@RequiredArgsConstructor
public class CorrelationIdFilter extends OncePerRequestFilter {

  public static final String HEADER = "x-correlation-id";
  public static final String ATTRIBUTE = CorrelationIdFilter.class.getName() + ".id";
  public static final String MDC_KEY = "correlationId";
  public static final String SPAN_TAG = "ftgo.correlation_id";
  private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9._-]{1,128}");

  private final Tracer tracer;

  @Override
  protected void doFilterInternal(
    HttpServletRequest request,
    HttpServletResponse response,
    FilterChain chain
  ) throws ServletException, IOException {
    String correlationId = correlationIdOf(request);
    request.setAttribute(ATTRIBUTE, correlationId);
    response.setHeader(HEADER, correlationId);
    Span span = tracer.currentSpan();
    if (span != null) {
      span.tag(SPAN_TAG, correlationId);
    }
    MDC.put(MDC_KEY, correlationId);
    try {
      chain.doFilter(request, response);
    } finally {
      MDC.remove(MDC_KEY);
    }
  }

  private static String correlationIdOf(HttpServletRequest request) {
    String incoming = request.getHeader(HEADER);
    if (incoming != null && FORMAT.matcher(incoming).matches()) {
      return incoming;
    }
    return UUID.randomUUID().toString();
  }
}
