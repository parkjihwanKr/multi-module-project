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
      event.getResponse().setAutoVerifyPhone(true);   // 전화번호 자동 검증 (필요시)
    }

    context.getLogger().log(
        "UserAttributes: " + event.getRequest().getUserAttributes().toString());

    // 이메일 도메인 제한 예시 (선택)
    String email = (String) event.getRequest().getUserAttributes().get("email");

    if (email != null && !email.endsWith("@daum.net")) {
      context.getLogger().log("Blocked signup: not allowed email domain => " + email);
      event.getResponse().setAutoConfirmUser(false);
    }

    var attrs = event.getRequest().getUserAttributes();
    String phone = attrs.get("phone_number");
    if (phone == null || !phone.matches("^\\+[1-9]\\d{1,14}$")) {
      attrs.remove("phone_number");           // 잘못된 형식은 드롭
      event.getResponse().setAutoVerifyPhone(false);
    }

    return event;
  }

  private void getContextLoggerMessage(Context context, String message){
    context.getLogger().log(message);
  }
}
