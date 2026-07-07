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

// 테스트 3
@Slf4j
public class PostConfirmationHandler
    implements RequestHandler<CognitoUserPoolPostConfirmationEvent, CognitoUserPoolPostConfirmationEvent> {

  private static final String POST_CONFIRMATION_PREFIX = "PostConfirmation_";
  private static final String SUB = "sub";
  private static final String EMAIL = "email";
  private static final String DEFAULT_NICKNAME = "아무개";
  private static final String NICKNAME = "nickname";
  private static final String NAME = "name";
  private static final String GENDER = "gender";
  private static final String PHONE_NUMBER = "phone_number";
  private static final String ADDRESS = "address";
  private static final String IDENTITIES = "identities";
  private final PostConfirmationApplicationServiceV1 applicationService;

  public PostConfirmationHandler() {
    this(CognitoTriggerWiring.postConfirmationApplicationService());
  }

  public PostConfirmationHandler(PostConfirmationApplicationServiceV1 applicationService) {
    this.applicationService =
        Objects.requireNonNull(applicationService, "applicationService must not be null");
  }

  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {
    if (event == null
        || event.getTriggerSource() == null
        || !event.getTriggerSource().startsWith(POST_CONFIRMATION_PREFIX)
        || event.getRequest() == null
        || event.getRequest().getUserAttributes() == null) {
      log.info("[PostConfirm] invalid or non-PostConfirmation call. fast-return.");
      return event;
    }

    Map<String, String> attrs = event.getRequest().getUserAttributes();
    String sub = attrs.get(SUB);
    String email = attrs.get(EMAIL);

    if (sub == null || sub.isBlank()) {
      log.info("[PostConfirm] missing sub. skip.");
      return event;
    }
    if (email == null || email.isBlank()) {
      log.info("[PostConfirm] missing email. skip. sub={}", sub);
      return event;
    }

    applicationService.postConfirm(
        toPostConfirmRequest(
        sub, email, DEFAULT_NICKNAME, firstText(attrs.get(NAME), attrs.get(NICKNAME)),
        attrs.get(GENDER), attrs.get(PHONE_NUMBER),
        attrs.get(ADDRESS), attrs.get(IDENTITIES)));

    log.info("[PostConfirm] done. sub={}", sub);
    return event;
  }

  private static PostConfirmRequest toPostConfirmRequest(
      String sub, String email, String nickname, String name,
      String gender, String phoneNumber, String address, String identitiesJson){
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
