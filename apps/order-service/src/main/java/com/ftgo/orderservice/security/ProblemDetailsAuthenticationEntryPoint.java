package com.ftgo.orderservice.security;

import com.ftgo.orderservice.exception.ProblemDetailsWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ProblemDetailsAuthenticationEntryPoint implements AuthenticationEntryPoint {

  private final ProblemDetailsWriter writer;

  @Override
  public void commence(
      HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
      throws IOException {
    response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
    writer.write(
        response,
        writer.problem(
            request,
            HttpStatus.UNAUTHORIZED,
            "auth.invalid_access_token",
            "A valid bearer access token is required.",
            List.of()));
  }
}
