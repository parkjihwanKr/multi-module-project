package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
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
import com.memecommerce.product.port.usecase.result.GetProductResult;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetProductDetailsHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final ProductApplicationServiceV1 productApplicationService;

  public GetProductDetailsHandler(){
    this(PlatformWiring.productApplicationService());
  }

  public GetProductDetailsHandler(ProductApplicationServiceV1 productApplicationService){
    this.productApplicationService = productApplicationService;
  }
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    // 1) ?占쎌슜???占쎌쬆
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(request);

    try {
      // 2) PathParam 추출
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("id")).map(String::trim).orElse("");
      if (productId.isEmpty())
        throw new IllegalArgumentException("productId占??占쎈떖 諛쏉옙? 紐삵뻽?占쎈땲??");

      // 3) ?占쏀뭹 媛?占쎌삤占?
      GetProductResult productResult = productApplicationService.getDetails(productId, sub);

      // 4) 占??占쎌꽦
      ProductView view = ProductApiConverter.toView(productResult);

      // 5) ?占쎈떟 諛섑솚
      StandardResponse<ProductView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (SecurityException forbidden) {
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), forbidden.getMessage(), t0);
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), bad.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}

