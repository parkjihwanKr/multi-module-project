package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.request.GatewayRequestParams;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import java.util.NoSuchElementException;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "soft-delete-product-adapters"
// Route Path :
//   PATCH /v1/products/{id}/soft-delete
@Slf4j
public class SoftDeleteProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ProductApplicationServiceV1 productApplicationService;

  public SoftDeleteProductHandler(){
    this(PlatformWiring.productApplicationService());
  }

  public SoftDeleteProductHandler(ProductApplicationServiceV1 productApplicationService){
    this.productApplicationService = productApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var req = new ApiGwV2RequestAdapter(event);
    String userSub = AuthClaims.extractSub(req);
    try {
      String id = GatewayRequestParams.requireQueryParam(req, "id");

      // 1) 상품 삭제
      productApplicationService.softDeleteOfRestore(
          ProductApiConverter.toDeleteRequest(id, userSub, true));

      // 2) 상품 삭제에 대한 응답뷰
      return ApiSuccessResponses.noContents(t0, event.getRequestContext().getRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (NoSuchElementException nee) {
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0);
    }
  }
}
