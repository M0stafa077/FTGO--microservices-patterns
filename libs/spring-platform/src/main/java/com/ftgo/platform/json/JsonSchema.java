package com.ftgo.platform.json;

import com.ftgo.platform.exception.FieldIssue;
import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SchemaRegistryConfig;
import com.networknt.schema.SpecificationVersion;
import com.networknt.schema.path.PathType;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class JsonSchema {

  private static final SchemaRegistry REGISTRY = schemaRegistry();

  private final Schema schema;

  public static JsonSchema load(String location) {
    try (InputStream stream = new ClassPathResource(location).getInputStream()) {
      return new JsonSchema(REGISTRY.getSchema(stream));
    } catch (IOException | RuntimeException exception) {
      throw new IllegalStateException(
        "Cannot load the schema " + location + " from the classpath",
        exception
      );
    }
  }

  public List<FieldIssue> issuesOf(JsonNode value) {
    return schema.validate(value).stream().map(JsonSchema::issueOf).toList();
  }

  private static SchemaRegistry schemaRegistry() {
    SchemaRegistryConfig config = SchemaRegistryConfig.builder()
      .formatAssertionsEnabled(true)
      .locale(Locale.ENGLISH)
      .pathType(PathType.JSON_POINTER)
      .build();

    return SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12, builder ->
      builder.schemaRegistryConfig(config)
    );
  }

  private static FieldIssue issueOf(Error error) {
    String location = "#" + error.getInstanceLocation();
    String property = error.getProperty();

    return switch (error.getKeyword()) {
      case "required" -> new FieldIssue(location + "/" + property, "is required");
      case "additionalProperties" -> new FieldIssue(location + "/" + property, "is not allowed");
      case "format" -> new FieldIssue(
        location,
        "must match format \"" + error.getArguments()[0] + "\""
      );
      default -> new FieldIssue(location, error.getMessage());
    };
  }
}
