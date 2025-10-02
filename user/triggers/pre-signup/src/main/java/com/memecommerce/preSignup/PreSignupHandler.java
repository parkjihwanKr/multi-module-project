package com.memecommerce.preSignup;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPreSignUpEvent;
import java.util.Map;
import java.util.Optional;

public class PreSignupHandler implements
    RequestHandler<CognitoUserPoolPreSignUpEvent, CognitoUserPoolPreSignUpEvent> {

  private static final String TRIGGER_EXTERNAL = "PreSignUp_ExternalProvider";
  private static final String EMAIL_VERIFIED   = "email_verified";

  @Override
  public CognitoUserPoolPreSignUpEvent handleRequest(CognitoUserPoolPreSignUpEvent event, Context context) {
    long entire_t0 = System.nanoTime();
    if (!TRIGGER_EXTERNAL.equals(event.getTriggerSource())) return event;

    var attrs = Optional.ofNullable(
        event.getRequest().getUserAttributes()).orElse(Map.of());
    String email = attrs.get("email");
    boolean hasEmail = email != null && !email.isBlank();
    boolean idpVerified = "true".equalsIgnoreCase(attrs.get(EMAIL_VERIFIED));

    // 정책: 특정 도메인만 가입 허용 (예: @daum.net)
    // 정책 추가 예정 : naver, google
    boolean domainAllowed = hasEmail && email.endsWith("@daum.net");

    // 최종 결정: email_verified는 IdP 검증 신호만으로, autoConfirm은 도메인 정책까지 만족해야
    boolean autoVerify  = hasEmail && idpVerified;
    boolean autoConfirm = hasEmail && idpVerified && domainAllowed;

    var resp = event.getResponse();
    resp.setAutoVerifyEmail(autoVerify);
    resp.setAutoConfirmUser(autoConfirm);

    context.getLogger().log("resp : "+resp);
    context.getLogger().log("event : "+event);
    long entire_t1 = System.nanoTime();
    // [PreSign] entire time : 2
    context.getLogger().log(
        "[PreSign] entire time : "+(entire_t1 - entire_t0) / 1_000_000);
    return event;
  }
}
