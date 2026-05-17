package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import java.util.Map;

// Lambda Func name : api-check-product-name-availability
// GET /v1/products/name/duplicate?name="?占쎈Т占?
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
      // 1) jwt token 안에서 sub 추출
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", t0);

      // 2) ?占쎈씪誘명꽣 異붿텧 占?寃占?
      Map<String, String> qs = event.getQueryStringParameters();
      String name = null;
      if (qs == null || qs.isEmpty())
        throw new IllegalArgumentException("荑쇰━?占쏀듃占??占쎈씪誘명꽣 異붿텧 ?占쏀뙣");
      name = qs.get("name");

      // 3) 以묐났 ?占쎌씤
      productApplicationService.checkDuplicateName(name);

      ProductView view = ProductApiConverter.toAvailNameView(name, true);
      StandardResponse<ProductView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(null, null, t0);
    }
  }
}

