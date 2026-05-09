package com.memecommerce.user.triggers.cognito.userpool.postauth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostAuthenticationEvent;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.user.port.app.UserApplicationServiceV1;
import com.memecommerce.user.port.usecase.general.response.TouchLastLoginUserResponse;
import com.memecommerce.user.triggers.cognito.userpool.bootstrap.CognitoHostedUiWarmupBootstrap;
import com.memecommerce.user.triggers.cognito.userpool.constants.CognitoUserPoolConstants;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.exception.SdkException;

@Slf4j
public class PostAuthenticationHandler
    implements RequestHandler<CognitoUserPoolPostAuthenticationEvent, CognitoUserPoolPostAuthenticationEvent> {

  private final UserApplicationServiceV1 userApplicationService;

  public PostAuthenticationHandler() {
    this(PlatformWiring.userApplicationService());
  }

  public PostAuthenticationHandler(UserApplicationServiceV1 userApplicationService) {
    this.userApplicationService =
        Objects.requireNonNull(userApplicationService, "userApplicationService must not be null");
  }

  static {
    CognitoHostedUiWarmupBootstrap.warmupIfNeeded();
  }

  @Override
  public CognitoUserPoolPostAuthenticationEvent handleRequest(
      CognitoUserPoolPostAuthenticationEvent event, Context context) {
    // 0) 핸들러 전체 처리 시간 측정
    long startedAtNanos = System.nanoTime();

    // 1) Warmup 또는 비정상 이벤트는 Cognito 흐름을 막지 않고 빠르게 반환
    if (event == null
        || event.getTriggerSource() == null
        || !event.getTriggerSource().startsWith(
        CognitoUserPoolConstants.TriggerSource.POST_AUTHENTICATION_PREFIX)
        || event.getRequest() == null
        || event.getRequest().getUserAttributes() == null) {
      log.info("[PostAuth] warmup, invalid event, or non-PostAuthentication call. fast-return.");
      return event;
    }

    // 2) Cognito userAttributes 에서 사용자 식별자 추출
    Map<String, String> attrs = event.getRequest().getUserAttributes();
    String sub = attrs.get(CognitoUserPoolConstants.Attr.SUB);

    // 3) sub 가 없으면 로그인 후처리 대상이 아니므로 스킵
    if (sub == null || sub.isBlank()) {
      log.info("[PostAuth] missing sub. skip.");
      return event;
    }

    try {
      // 4) 마지막 로그인 시간 갱신
      TouchLastLoginUserResponse response = userApplicationService.touchLastLogin(sub);
      log.info(
          "[PostAuth] done. requestId={}, sub={}, lastLoginAt={}, elapsedMs={}",
          requestId(context),
          response.getSub(),
          response.getLastLoginAt(),
          elapsedMillis(startedAtNanos));
    } catch (IllegalArgumentException e) {
      log.warn(
          "[PostAuth] invalid argument. requestId={}, sub={}, msg={}",
          requestId(context),
          sub,
          e.getMessage());
    } catch (IllegalStateException e) {
      log.warn(
          "[PostAuth] invalid state. requestId={}, sub={}, msg={}",
          requestId(context),
          sub,
          e.getMessage());
    } catch (SdkException e) {
      log.error(
          "[PostAuth] aws sdk error. requestId={}, sub={}, msg={}",
          requestId(context),
          sub,
          e.getMessage());
    } catch (RuntimeException e) {
      log.error(
          "[PostAuth] runtime error. requestId={}, sub={}, type={}, msg={}",
          requestId(context),
          sub,
          e.getClass().getSimpleName(),
          e.getMessage());
    } catch (Exception e) {
      log.error(
          "[PostAuth] error. requestId={}, sub={}, msg={}",
          requestId(context),
          sub,
          e.getMessage());
    }

    return event;
  }

  private static String requestId(Context context) {
    return context == null ? null : context.getAwsRequestId();
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000;
  }
}
