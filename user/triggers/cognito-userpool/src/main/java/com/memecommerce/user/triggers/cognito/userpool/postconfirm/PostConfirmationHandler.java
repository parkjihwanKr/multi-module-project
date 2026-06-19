package com.memecommerce.user.triggers.cognito.userpool.postconfirm;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostConfirmationEvent;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.api.converter.UserApiConverter;
import com.memecommerce.user.port.app.AuthApplicationServiceV1;
import com.memecommerce.user.triggers.cognito.userpool.bootstrap.CognitoHostedUiWarmupBootstrap;
import com.memecommerce.user.triggers.cognito.userpool.constants.CognitoUserPoolConstants;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PostConfirmationHandler
    implements RequestHandler<CognitoUserPoolPostConfirmationEvent, CognitoUserPoolPostConfirmationEvent> {

  // 테스트 v2
  private final AuthApplicationServiceV1 authApplicationService;

  public PostConfirmationHandler() {
    this(PlatformWiring.authApplicationService());
  }

  public PostConfirmationHandler(AuthApplicationServiceV1 authApplicationService) {
    this.authApplicationService =
        Objects.requireNonNull(authApplicationService, "authApplicationService must not be null");
  }

  static {
    CognitoHostedUiWarmupBootstrap.warmupIfNeeded();
  }

  @Override
  public CognitoUserPoolPostConfirmationEvent handleRequest(
      CognitoUserPoolPostConfirmationEvent event, Context context) {

    if (event == null
        || event.getTriggerSource() == null
        || !event.getTriggerSource().startsWith(
        CognitoUserPoolConstants.TriggerSource.POST_CONFIRMATION_PREFIX)
        || event.getRequest() == null
        || event.getRequest().getUserAttributes() == null) {
      log.info("[PostConfirm] warmup or non-PostConfirmation call. fast-return.");
      return event;
    }

    Map<String, String> attrs = event.getRequest().getUserAttributes();
    String sub = attrs.get(CognitoUserPoolConstants.Attr.SUB);
    String email = attrs.get(CognitoUserPoolConstants.Attr.EMAIL);
    String nickname = attrs.get(CognitoUserPoolConstants.Attr.NICKNAME);
    String name = attrs.get(CognitoUserPoolConstants.Attr.NAME);
    String gender = attrs.get(CognitoUserPoolConstants.Attr.GENDER);
    String phoneNumber = attrs.get(CognitoUserPoolConstants.Attr.PHONE_NUMBER);
    String address = attrs.get(CognitoUserPoolConstants.Attr.ADDRESS);
    String identitiesJson = attrs.get(CognitoUserPoolConstants.Attr.IDENTITIES);

    if (sub == null || sub.isBlank()) {
      log.info("[PostConfirm] missing sub. skip.");
      return event;
    }
    if (email == null || email.isBlank()) {
      log.info("[PostConfirm] missing email. skip. sub={}", sub);
      return event;
    }

    authApplicationService.postConfirm(
        UserApiConverter.toPostConfirmRequest(
            sub, email, nickname, name, gender, phoneNumber, address, identitiesJson));

    log.info("[PostConfirm] done. sub={}", sub);
    return event;
  }
}
