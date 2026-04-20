package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import java.util.Map;

// Lambda Func name : api-check-product-name-availability
// GET /v1/products/name/duplicate?name="아무개"
public class CheckProductNameAvailabilityHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final ProductApplicationServiceV1 productApplicationService;

  public CheckProductNameAvailabilityHandler(){
    this(PlatformWiring.productApplicationService());
  }

  public CheckProductNameAvailabilityHandler(ProductApplicationServiceV1 productApplicationService){
    this.productApplicationService = productApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    try {
      // 1) sub 검증
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);

      // 2) 파라미터 추출 및 검증
      Map<String, String> qs = event.getQueryStringParameters();
      String name = null;
      if (qs == null || qs.isEmpty())
        throw new IllegalArgumentException("쿼리스트링 파라미터 추출 실패");
      name = qs.get("name");

      // 3) 중복 확인
      productApplicationService.checkDuplicateName(name);

      ProductView view = ProductApiConverter.toAvailNameView(name, true);
      StandardResponse<ProductView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.serverError(null, null, t0);
    }
  }
}
