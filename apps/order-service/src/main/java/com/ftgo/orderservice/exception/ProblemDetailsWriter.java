package com.ftgo.orderservice.exception;

import com.ftgo.orderservice.observability.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class ProblemDetailsWriter {

  private static final String TYPE_PREFIX = "urn:ftgo:problem:";

  private static final Map<Integer, String> TITLES =
      Map.of(
          400, "Bad Request",
          401, "Unauthorized",
          403, "Forbidden",
          404, "Not Found",
          405, "Method Not Allowed",
          409, "Conflict",
          415, "Unsupported Media Type",
          422, "Unprocessable Entity",
          500, "Internal Server Error",
          503, "Service Unavailable");

  private final JsonMapper jsonMapper;

  public ProblemDetail problem(
      HttpServletRequest request,
      HttpStatusCode status,
      String code,
      String detail,
      List<FieldIssue> issues) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setType(URI.create(TYPE_PREFIX + code));
    problem.setTitle(titleOf(status));
    problem.setInstance(instanceOf(request));
    problem.setProperty("code", code);
    problem.setProperty("correlationId", correlationIdOf(request));
    if (!issues.isEmpty()) {
      problem.setProperty("errors", issues);
    }
    return problem;
  }

  public ResponseEntity<Object> response(ProblemDetail problem) {
    return ResponseEntity.status(problem.getStatus())
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }

  public void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
    response.setStatus(problem.getStatus());
    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    jsonMapper.writeValue(response.getOutputStream(), problem);
  }

  private static String titleOf(HttpStatusCode status) {
    String title = TITLES.get(status.value());
    if (title != null) {
      return title;
    }
    HttpStatus known = HttpStatus.resolve(status.value());
    return known == null ? "Error" : known.getReasonPhrase();
  }

  private static URI instanceOf(HttpServletRequest request) {
    String path = request.getRequestURI();
    String query = request.getQueryString();
    try {
      return URI.create(query == null ? path : path + "?" + query);
    } catch (IllegalArgumentException invalidQuery) {
      return URI.create(path);
    }
  }

  private static @Nullable Object correlationIdOf(HttpServletRequest request) {
    return request.getAttribute(CorrelationIdFilter.ATTRIBUTE);
  }
}
