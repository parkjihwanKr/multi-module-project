package com.memecommerce.preSignup;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPreSignUpEvent;

public class PreSignupHandler implements
    RequestHandler<CognitoUserPoolPreSignUpEvent, CognitoUserPoolPreSignUpEvent> {

  @Override
  public CognitoUserPoolPreSignUpEvent handleRequest(CognitoUserPoolPreSignUpEvent event, Context context) {
    context.getLogger().log("PreSignUp triggered for user: " + event.getUserName()
        + ", triggerSource=" + event.getTriggerSource());

    // 외부 IdP(OIDC)라면 autoConfirmUser, autoVerifyEmail 활성화
    if ("PreSignUp_ExternalProvider".equals(event.getTriggerSource())) {
      event.getResponse().setAutoConfirmUser(true);   // 자동 confirm
      event.getResponse().setAutoVerifyEmail(true);   // 이메일 자동 검증
    }

    context.getLogger().log(
        "UserAttributes: " + event.getRequest().getUserAttributes().toString());

    // 이메일 도메인 제한 예시 (선택)
    String email = (String) event.getRequest().getUserAttributes().get("email");

    if (email != null && !email.endsWith("@daum.net")) {
      context.getLogger().log("Blocked signup: not allowed email domain => " + email);
      event.getResponse().setAutoConfirmUser(false);
    }

    context.getLogger().log("event : "+event.toString());

    return event;
  }
}
