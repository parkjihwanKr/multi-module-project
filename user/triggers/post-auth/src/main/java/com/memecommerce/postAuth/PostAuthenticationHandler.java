package com.memecommerce.postAuth;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.CognitoUserPoolPostAuthenticationEvent;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.factory.UserServiceFactory;

public class PostAuthenticationHandler
    implements RequestHandler<CognitoUserPoolPostAuthenticationEvent, CognitoUserPoolPostAuthenticationEvent> {
  
  // 콜드스타트 최적화: 한번 조립한 Service 재사용
  private static volatile UserServiceV1 userService;

  @Override
  public CognitoUserPoolPostAuthenticationEvent handleRequest(
      CognitoUserPoolPostAuthenticationEvent event, Context context) {
    context.getLogger().log("Post Authentication handler start...");
    long entire_t0 = System.nanoTime();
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
      String sub = attrs.get("sub");
      userService.touchLastLogin(sub);

      context.getLogger().log(
          "[PostAuth] ok requestId=" + context.getAwsRequestId()+ " sub : " + sub);
    } catch (Exception e) {
      context.getLogger().log(
          "[PostAuth] error requestId=" + context.getAwsRequestId()
              + " msg=" + e.getMessage());
    }
    // 반드시 원본 이벤트 반환하여 Cognito 플로우 계속
    long entire_t1 = System.nanoTime();
    context.getLogger().log(
        "[PostAuth] entire time : "+(entire_t1 - entire_t0) / 1_000_000);
    return event;
  }
}
