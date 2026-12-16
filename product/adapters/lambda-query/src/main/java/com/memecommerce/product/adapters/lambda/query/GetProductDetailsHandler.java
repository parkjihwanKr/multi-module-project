package com.memecommerce.product.adapters.lambda.query;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memcommerce.product.wiring.query.ProductQueryWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.response.GetProductResponse;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda 함수명: "get-product-details-adapters"
// 요청 경로: GET /v1/products/{id}
@Slf4j
public class GetProductDetailsHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final GetProductApplicationServiceV1 applicationService;

  public GetProductDetailsHandler() {
    this(ProductQueryWiring.applicationService());
  }

  public GetProductDetailsHandler(GetProductApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
      var req = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(req);

      // 3) PathParam 추출
      String id = GatewayRequestParams.requirePathParam(req, "id");

      // 4) 상품 조회 요청
      GetProductResponse response =
          applicationService.getDetails(ProductApiConverter.toGetDetailsRequest(sub, id));

      // 5) 상품 조회 최종 응답
      StandardResponse<GetProductResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (SecurityException exception) {
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), exception.getMessage(), startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}
