package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.promotion.port.app.PromotionApplicationServiceV1;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : soft-delete-hot-deal-product-adapters
// Route Path : DELETE /v1/products/{id}/hot-deal
@Slf4j
public class SoftDeletePromotionHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PromotionApplicationServiceV1 promotionApplicationService;
  public SoftDeletePromotionHandler(
      PromotionApplicationServiceV1 promotionApplicationService){
    this.promotionApplicationService = promotionApplicationService;
  }
  public SoftDeletePromotionHandler(){
    this(PlatformWiring.promotionApplicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){

    long t0 = System.nanoTime();
    try {

      return ApiSuccessResponses.ok(null, t0, context.getAwsRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "에러", t0);
    }
  }
}
