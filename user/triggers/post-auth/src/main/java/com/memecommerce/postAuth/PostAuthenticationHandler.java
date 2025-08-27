package com.memecommerce.postAuth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostAuthenticationEvent;
import com.memecommerce.user.domain.service.UserServiceV1; // 인터페이스로 교체
import com.memecommerce.user.infra.factory.UserServiceFactory;

public class PostAuthenticationHandler
    implements RequestHandler<CognitoUserPoolPostAuthenticationEvent, CognitoUserPoolPostAuthenticationEvent> {

  // 콜드스타트 최적화: 한번 조립한 Service 재사용
  private static volatile UserServiceV1 userService;

  @Override
  public CognitoUserPoolPostAuthenticationEvent handleRequest(
      CognitoUserPoolPostAuthenticationEvent event, Context context) {
    context.getLogger().log("Post Authentication handler start...");
    
    if (userService == null) {
      synchronized (PostAuthenticationHandler.class) {
        if (userService == null) {
          userService = UserServiceFactory.fromEnv();
        }
      }
    }

    try {
      var attrs = event.getRequest().getUserAttributes();
      context.getLogger().log("userAttributes : "+ attrs.toString());
      String sub      = event.getUserName();
      String provider = (attrs.get("custom:provider") != null)
          ? attrs.get("custom:provider")
          : "OIDC";
      // 멱등 유즈케이스 호출 (메서드명은 실제 도메인에 맞게 조정)
      // 예: 최근 로그인 시각 갱신, 감사로그 적재, 프로필 동기화 등
      userService.touchLastLogin(sub);

      context.getLogger().log("[PostAuth] ok requestId=" + context.getAwsRequestId()
          + " sub=" + sub + " provider=" + provider);
    } catch (Exception e) {
      // PostAuth 실패는 로그인 자체를 실패시킬 수 있음 → 삼키고 기록만 남김
      context.getLogger().log("[PostAuth] error requestId=" + context.getAwsRequestId()
          + " msg=" + e.getMessage());
      // 필요시 Dead Letter Queue 등으로 비동기 리포팅 고려
    }
    // 반드시 원본 이벤트 반환하여 Cognito 플로우 계속
    return event;
  }
}
