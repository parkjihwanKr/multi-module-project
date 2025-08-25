package com.memecommerce.postConfirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import java.time.Instant;
import java.util.Map;

public class PostConfirmationHandler implements
    RequestHandler<CognitoUserPoolPostConfirmationEvent, CognitoUserPoolPostConfirmationEvent> {

  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {

    // 1) 유저 속성 추출
    Map<String, String> attrs = event.getRequest().getUserAttributes();
    // Cognito 표준 키들
    String userId = attrs.get("sub"); // 필수
    String email = attrs.get("email");
    String phoneNumber = attrs.get("phone_number");
    String name = firstNonBlank(attrs.get("name"), attrs.get("given_name"));
    // 외부 IdP 이름(카카오) 힌트: event.getUserName()가 "KAKAO_xxx" 형태일 수 있음
    String provider = inferProvider(event.getUserName());

    Instant now = Instant.now();

    return event;
  }

  private static String firstNonBlank(String a, String b) {
    if (a != null && !a.isBlank()) return a;
    if (b != null && !b.isBlank()) return b;
    return null;
  }

  private static String inferProvider(String userNameFromEvent) {
    if (userNameFromEvent == null) return "UNKNOWN";
    // 예: "KAKAO_1234567890" / "Google_abcdef"
    int idx = userNameFromEvent.indexOf('_');
    if (idx > 0) {
      return userNameFromEvent.substring(0, idx).toUpperCase();
    }
    return "UNKNOWN";
  }
}
