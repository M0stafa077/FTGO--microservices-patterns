package com.ftgo.orderservice.security;

import com.ftgo.orderservice.exception.ProblemDetailsWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class BearerTokenFailureHandler implements AuthenticationFailureHandler {

  private final ProblemDetailsAuthenticationEntryPoint entryPoint;
  private final ProblemDetailsWriter writer;

  @Override
  public void onAuthenticationFailure(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
      throws IOException {
    if (!(exception instanceof AuthenticationServiceException)) {
      entryPoint.commence(request, response, exception);
      return;
    }
    log.error("Request failed with auth.keys_unavailable", exception);
    writer.write(
        response,
        writer.problem(
            request,
            HttpStatus.SERVICE_UNAVAILABLE,
            "auth.keys_unavailable",
            "A dependency is temporarily unavailable. Retry later.",
            List.of()));
  }
}
