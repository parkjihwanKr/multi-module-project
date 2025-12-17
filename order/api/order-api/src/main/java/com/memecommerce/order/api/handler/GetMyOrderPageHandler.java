package com.memecommerce.order.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.view.OrderView;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.lambda.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.ApiSuccessResponses;
import com.memecommerce.platform.adapters.lambda.ErrorCode;
import com.memecommerce.platform.adapters.lambda.order.OrderPorts;
import com.memecommerce.platform.adapters.lambda.user.UserPorts;
import com.memecommerce.user.port.service.UserServiceV1;
import java.util.Map;

// Lambda Func name : orders-api-get-my-page
// Route Path : /v1/orders/me
public class GetMyOrderPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final int DEFAULT_SIZE = 20;
  private static final int MIN_SIZE = 1;
  private static final int MAX_SIZE = 100;
  private static final UserServiceV1 userService = UserPorts.userService();
  private static final OrderServiceV1 orderService = OrderPorts.orderService();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    // 1) sub 검증
    var request = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank()) {
      return ApiErrorResponses.forbidden("UNAUTHORIZED", "유효한 사용자 정보가 없습니다.", t0);
    }

    try {
      // 2) QueryStringParameters 파싱 (cursor 기반)
      Map<String, String> qs = event.getQueryStringParameters();

      String cursor = qs == null ? null : trimToNull(qs.get("cursor"));
      int size = PageRequest.parseIntOrClamp(
          qs == null ? null : qs.get("size"),
          DEFAULT_SIZE,
          MIN_SIZE,
          MAX_SIZE
      );

      String status = qs == null ? null : trimToNull(qs.get("status"));
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 3) 유저 확인
      String orderedNickname = userService.getNickname(sub);

      // 4) 서비스 호출
      PageResult<Order> result
          = orderService.getMyOrderPage(orderedNickname, status, pageRequest);

      // 5) 응답
      return ApiSuccessResponses.ok(result, t0, context.getAwsRequestId());

    } catch (IllegalStateException ise) {
      return ApiErrorResponses.serverError(
          ErrorCode.INVALID_JSON.getCode(), ise.getMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (DomainException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }

  private static String trimToNull(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
