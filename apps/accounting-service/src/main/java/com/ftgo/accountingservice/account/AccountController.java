package com.ftgo.accountingservice.account;

import com.ftgo.accountingservice.account.dtos.AuthorizationResponse;
import com.ftgo.platform.security.Caller;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
class AccountController {

  private final AccountService accountService;

  @GetMapping("/{accountId}/authorizations/{orderId}")
  AuthorizationResponse getAuthorization(
    @AuthenticationPrincipal Jwt token,
    @PathVariable UUID accountId,
    @PathVariable UUID orderId
  ) {
    return AuthorizationResponse.of(
      accountService.getAuthorization(accountId, orderId, Caller.of(token))
    );
  }
}
