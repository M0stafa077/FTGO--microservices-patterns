package com.ftgo.orderservice.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.stereotype.Component;

@Component
class OrderDatabaseConnectionDetails implements JdbcConnectionDetails {

  private static final int DEFAULT_PORT = 5432;

  private final String jdbcUrl;
  private final String username;
  private final String password;

  OrderDatabaseConnectionDetails(DatabaseSettings settings) {
    URI url = URI.create(settings.url());
    String userInfo = url.getRawUserInfo();
    if (userInfo == null || !userInfo.contains(":")) {
      throw new IllegalArgumentException(
        "ftgo.database.url must contain a user name and a password"
      );
    }

    int separator = userInfo.indexOf(':');
    this.username = decode(userInfo.substring(0, separator));
    this.password = decode(userInfo.substring(separator + 1));
    int port = url.getPort() == -1 ? DEFAULT_PORT : url.getPort();

    String query = url.getRawQuery() == null ? "" : "?" + url.getRawQuery();
    this.jdbcUrl = "jdbc:postgresql://" + url.getHost() + ":" + port + url.getRawPath() + query;
  }

  private static String decode(String value) {
    return URLDecoder.decode(value, StandardCharsets.UTF_8);
  }

  @Override
  public String getJdbcUrl() {
    return jdbcUrl;
  }

  @Override
  public String getUsername() {
    return username;
  }

  @Override
  public String getPassword() {
    return password;
  }
}
