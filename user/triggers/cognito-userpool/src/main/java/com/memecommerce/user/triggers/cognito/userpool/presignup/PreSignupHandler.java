package com.memecommerce.user.triggers.cognito.userpool.presignup;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPreSignUpEvent;
import com.memecommerce.user.triggers.cognito.userpool.constants.CognitoUserPoolConstants;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

/**
 * 외부 Provider 사전 가입 처리
 * Kakao, Naver, Google 허용 예정 -> 현재는 Kakao만 허용
 * */
@Slf4j
public class PreSignupHandler
    implements RequestHandler<CognitoUserPoolPreSignUpEvent, CognitoUserPoolPreSignUpEvent> {

  @Override
  public CognitoUserPoolPreSignUpEvent handleRequest(
      CognitoUserPoolPreSignUpEvent event, Context context) {

    if (event == null || event.getRequest() == null) {
      log.info("[PreSignup] invalid event. skip.");
      return event;
    }

    if (!CognitoUserPoolConstants.TriggerSource.PRE_SIGN_UP_EXTERNAL_PROVIDER
        .equals(event.getTriggerSource())) {
      log.info("[PreSignup] non external provider. skip.");
      return event;
    }

    Map<String, String> attrs =
        Optional.ofNullable(event.getRequest().getUserAttributes()).orElse(Map.of());

    String email = attrs.get(CognitoUserPoolConstants.Attr.EMAIL);
    boolean hasEmail = email != null && !email.isBlank();
    boolean emailVerified =
        "true".equalsIgnoreCase(attrs.get(CognitoUserPoolConstants.Attr.EMAIL_VERIFIED));

    var response = event.getResponse();
    response.setAutoVerifyEmail(hasEmail && emailVerified);
    response.setAutoConfirmUser(hasEmail);

    log.info(
        "[PreSignup] done. hasEmail={}, emailVerified={}, triggerSource={}",
        hasEmail,
        emailVerified,
        event.getTriggerSource());

    return event;
  }
}