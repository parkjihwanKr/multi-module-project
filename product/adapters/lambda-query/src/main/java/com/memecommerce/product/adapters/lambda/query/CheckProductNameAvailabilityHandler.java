package com.memecommerce.product.adapters.lambda.query;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memcommerce.product.wiring.query.ProductQueryWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import java.util.Map;
import java.util.Objects;

// Lambda 함수명: "check-product-name-availability-adapters"
// 요청 경로: GET /v1/products/name/duplicate?productName=productName
public class CheckProductNameAvailabilityHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final GetProductApplicationServiceV1 applicationService;

  public CheckProductNameAvailabilityHandler() {
    this(ProductQueryWiring.applicationService());
  }

  public CheckProductNameAvailabilityHandler(GetProductApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 1) jwt token 안에서 sub 추출
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", startedAtNanos);

      // 2) 상품 productName
      Map<String, String> qs = event.getQueryStringParameters();
      String name = qs.get("productName");

      // 3) 상품 명 체크
      applicationService.checkDuplicateName(name);
      return ApiSuccessResponses.ok(
          "해당 상품명을 사용할 수 있습니다.",
          startedAtNanos,
          (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(null, null, startedAtNanos);
    }
  }
}
