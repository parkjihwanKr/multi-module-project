package com.memecommerce.user.adapters.lambda.cognito.postauth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostAuthenticationEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.user.auth.contract.app.PostAuthenticationApplicationServiceV1;
import com.memecommerce.user.auth.contract.usecase.response.TouchLastLoginUserResponse;
import com.memecommerce.user.wiring.cognito.CognitoTriggerWiring;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PostAuthenticationHandler
    implements RequestHandler<
        CognitoUserPoolPostAuthenticationEvent, CognitoUserPoolPostAuthenticationEvent> {

  private final PostAuthenticationApplicationServiceV1 applicationService;

  public PostAuthenticationHandler() {
    this(CognitoTriggerWiring.postAuthenticationApplicationService());
  }

  public PostAuthenticationHandler(PostAuthenticationApplicationServiceV1 applicationService) {
    this.applicationService =
        Objects.requireNonNull(applicationService, "applicationService must not be null");
  }

  @Override
  public CognitoUserPoolPostAuthenticationEvent handleRequest(
      CognitoUserPoolPostAuthenticationEvent event, Context context) {
    // 0) 핸들러 전체 처리 시간 측정
    long startedAtNanos = System.nanoTime();

    // 1) Warmup 또는 비정상 이벤트는 Cognito 흐름을 막지 않고 빠르게 반환
    if (event == null
        || event.getTriggerSource() == null
        || !event
            .getTriggerSource()
            .startsWith(CognitoUserPoolConstants.TriggerSource.POST_AUTHENTICATION_PREFIX)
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
      TouchLastLoginUserResponse response = applicationService.touchLastLogin(sub);
      log.info(
          "[PostAuth] done. requestId={}, sub={}, lastLoginAt={}, elapsedMs={}",
          requestId(context),
          response.getSub(),
          response.getLastLoginAt(),
          elapsedMillis(startedAtNanos));
    } catch (IllegalArgumentException exception) {
      log.warn(
          "[PostAuth] invalid argument. requestId={}, sub={}, msg={}",
          requestId(context),
          sub,
          exception.getMessage());
    } catch (IllegalStateException exception) {
      log.warn(
          "[PostAuth] invalid state. requestId={}, sub={}, msg={}",
          requestId(context),
          sub,
          exception.getMessage());
    } catch (BusinessException exception) {
      log.error(
          "[PostAuth] runtime error. requestId={}, sub={}, type={}, msg={}",
          requestId(context),
          sub,
          exception.getClass().getSimpleName(),
          exception.getMessage());
    } catch (RuntimeException exception) {
      log.error(
          "[PostAuth] runtime error. requestId={}, sub={}, type={}, msg={}",
          requestId(context),
          sub,
          exception.getClass().getSimpleName(),
          exception.getMessage());
    } catch (Exception exception) {
      log.error(
          "[PostAuth] error. requestId={}, sub={}, msg={}",
          requestId(context),
          sub,
          exception.getMessage());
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
