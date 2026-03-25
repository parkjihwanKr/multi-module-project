package com.memecommerce.user.api.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.memecommerce.user.port.usecase.general.response.RefreshResponse;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthView {
  private final String outcome;
  private final String message;
  private final Map<String, String> headers;
  private final List<String> cookies;
  private final String sessionId;

  public static AuthView fromResp(RefreshResponse response){
    return AuthView.builder()
        .outcome(response.getOutcome())
        .message(response.getMessage())
        .headers(response.getHeaders())
        .cookies(response.getCookies())
        .sessionId(response.getSessionId())
        .build();
  }
}
