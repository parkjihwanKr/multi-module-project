package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.port.service.OrderApplicationServiceV2;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.platform.adapters.core.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.core.response.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.core.response.ApiSuccessResponses;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Map;

// Lambda Func name : orders-api-get-summarized
// Route Path : GET /v1/orders/summarized?cursor=xxx&size=20&status=PREPARE
public class GetMyProductOrderSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final OrderApplicationServiceV2 orderApplicationService
      = PlatformWiring.orderApplicationService();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    try {
      // 1) 사용자 검증
      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);
      }

      // 2) queryStringParam 추출
      Map<String, String> qs =
          event.getQueryStringParameters() == null ? Map.of() : event.getQueryStringParameters();
      String cursor = PageRequest.trimToNull(qs.get(PageQueryParamNames.CURSOR));

      int size = PageRequest.parseIntOrClamp(
          qs.get(PageQueryParamNames.SIZE), PageRequestDefaults.DEFAULT_SIZE,
          PageRequestDefaults.MIN_SIZE, PageRequestDefaults.MAX_SIZE);

      // status는 여기서는 trim만.
      String status = PageRequest.trimToNull(qs.get(PageQueryParamNames.STATUS));
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 3) 오케스트레이션
      PageResult<GetMyProductOrderResult> myPageResult =
          orderApplicationService.getMyProductSummarizedPage(
              OrderApiConverter.toGetMyProductOrderPageCommand(sub, status, pageRequest));

      // 4) 응답
      StandardResponse<PageResult<GetMyProductOrderResult>> payload = StandardResponse.ok(myPageResult);
      return ApiSuccessResponses.ok(payload, t0, event.getRequestContext().getRequestId());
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
}
