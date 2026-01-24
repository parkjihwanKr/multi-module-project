package com.memecommerce.user.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.common.warmup.core.WarmupCore;
import com.memecommerce.common.warmup.ddb.WarmupDdb;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.gateway.GatewayHttpResponse;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.GatewayResponsesV2;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.user.api.dto.UserView;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.port.service.UserServiceV1;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetMyInfoHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final UserServiceV1 userService = UserPorts.userService();

  static {
    try {
      // 1) 경량 URL 예열을 위해
      WarmupCore.base();

      // 2) DDB 커넥션/엔드포인트 예열 (테이블/PK명은 실제 값으로) -> 실제 2.6s~3s 정도 걸림
      String usersTable = System.getenv()
          .getOrDefault("USERS_TABLE", "memecommerce-users");
      if (!usersTable.isBlank()) {
        WarmupDdb.warmup(AwsClients.DDB, usersTable, "sub");
      }

      log.info("GetMyInfoHandler primed: usersTable={}", usersTable);
    } catch (Throwable t) {
      log.warn("GetMyInfoHandler priming failed: {}", t.toString());
    }
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    try {
      // 1) CORS Preflight
      if ("OPTIONS".equalsIgnoreCase(req.method())) {
        return GatewayResponsesV2.toGateway(
            GatewayHttpResponse.noContentWithCreds());
      }

      // 2) 사용자 식별자 추출 (JWT authorizer claims)
      String sub = extractSub(req);
      if (isBlank(sub))
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 3) 유저 조회
      User user = userService.getUserInfo(sub);

      // 4) 응답 구성
      UserView view = UserView.toView(
          user.getId(), user.getName(), user.getNickname(),
          user.getPhoneNumber(), user.getEmail(), user.getAddress(),
          user.getRole().getAuthority(), user.getSub(), user.getStatus(), user.getCreatedAt());
      StandardResponse<UserView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (UserCustomException ce) {
      String errorCode = ce.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode, ce.getMessage(), t0);
    } catch (Exception e) {
      log.info("GetMyInfo error: " + e.getMessage());
      return ApiErrorResponses.serverError(
          GlobalExceptionCode.SERVER_ERROR.getErrorCode(),
          GlobalExceptionCode.SERVER_ERROR.getMessage(), t0);
    }
  }

  private static String extractSub(GatewayHttpRequest req) {
    Map<String, Object> claims = req.claims();
    if (claims == null || claims.isEmpty()) return null;
    return claims.get("sub").toString();
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
