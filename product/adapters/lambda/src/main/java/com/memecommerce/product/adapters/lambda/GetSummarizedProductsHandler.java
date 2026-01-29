package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.BaseException;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.adapters.core.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.core.response.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.core.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.view.ProductPageView.PageView;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.usecase.result.GetSummarizedProductResult;
import com.memecommerce.product.wiring.ProductWiring;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GetSummarizedProductsHandler implements
    RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final ProductApplicationServiceV1 productApplicationService
      = PlatformWiring.productApplicationService();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);

    // 1) 사용자 Sub
    String sub = AuthClaims.extractSub(request);

    try {
      // 2) 페이지 조회
      PageResult<GetSummarizedProductResult> page =
          productApplicationService.getProductsPage(event.getQueryStringParameters(), sub);

      // 3) View 변환 (Converter)
      PageView view = ProductApiConverter.toPageView(page);

      // 4) 응답
      StandardResponse<PageView> payload =
          StandardResponse.ok(view);

      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());

    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (BaseException be) {
      String errorCode = be.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode, be.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0);
    }
  }
}
