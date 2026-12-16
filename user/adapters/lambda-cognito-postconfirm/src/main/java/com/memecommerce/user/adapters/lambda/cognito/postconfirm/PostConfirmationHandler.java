package com.memecommerce.user.adapters.lambda.cognito.postconfirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import com.memecommerce.user.auth.contract.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.request.PostConfirmRequest;
import com.memecommerce.user.wiring.cognito.CognitoTriggerWiring;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// 테스트 4
@Slf4j
public class PostConfirmationHandler
    implements RequestHandler<
        CognitoUserPoolPostConfirmationEvent, CognitoUserPoolPostConfirmationEvent> {
  private final PostConfirmationApplicationServiceV1 applicationService;

  public PostConfirmationHandler() {
    // userPoolId는 실제 이벤트에서 결정하므로 런타임 생성 시 wiring을 지연한다.
    this.applicationService = null;
  }

  public PostConfirmationHandler(PostConfirmationApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {
    if (event == null
        || event.getTriggerSource() == null
        || !event.getTriggerSource().startsWith(CognitoUserPoolConstants.POST_CONFIRMATION_PREFIX)
        || event.getRequest() == null
        || event.getRequest().getUserAttributes() == null) {
      log.info("[PostConfirm] invalid or non-PostConfirmation call. fast-return.");
      return event;
    }

    Map<String, String> attrs = event.getRequest().getUserAttributes();
    String sub = attrs.get(CognitoUserPoolConstants.SUB);
    String email = attrs.get(CognitoUserPoolConstants.EMAIL);

    if (sub == null || sub.isBlank()) {
      log.info("[PostConfirm] missing sub. skip.");
      return event;
    }
    if (email == null || email.isBlank()) {
      log.info("[PostConfirm] missing email. skip. sub={}", sub);
      return event;
    }

    postConfirmationApplicationService(event)
        .postConfirm(
            toPostConfirmRequest(
                sub,
                email,
                firstText(
                    attrs.get(CognitoUserPoolConstants.NICKNAME),
                    attrs.get(CognitoUserPoolConstants.NAME),
                    CognitoUserPoolConstants.DEFAULT_NICKNAME),
                firstText(
                    attrs.get(CognitoUserPoolConstants.NAME),
                    attrs.get(CognitoUserPoolConstants.NICKNAME)),
                attrs.get(CognitoUserPoolConstants.GENDER),
                attrs.get(CognitoUserPoolConstants.PHONE_NUMBER),
                attrs.get(CognitoUserPoolConstants.ADDRESS),
                attrs.get(CognitoUserPoolConstants.IDENTITIES)));

    log.info("[PostConfirm] done. sub={}", sub);
    return event;
  }

  private PostConfirmationApplicationServiceV1 postConfirmationApplicationService(
      CognitoUserPoolPostConfirmationEvent event) {
    if (applicationService != null) {
      return applicationService;
    }
    return CognitoTriggerWiring.postConfirmationApplicationService(event.getUserPoolId());
  }

  private static PostConfirmRequest toPostConfirmRequest(
      String sub,
      String email,
      String nickname,
      String name,
      String gender,
      String phoneNumber,
      String address,
      String identitiesJson) {
    return PostConfirmRequest.builder()
        .sub(sub)
        .email(email)
        .nickname(nickname)
        .name(name)
        .gender(gender)
        .phoneNumber(phoneNumber)
        .address(address)
        .identitiesJson(identitiesJson)
        .build();
  }

  private static String firstText(String... values) {
    if (values == null) {
      return null;
    }
    for (String value : values) {
      if (value != null && !value.isBlank()) {
        return value;
      }
    }
    return null;
  }
}
