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
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import com.memecommerce.product.port.usecase.response.ApproveRejectProductResponse;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "reject-product-adapters"
// Route Path : PATCH /v1/products/{id}/reject
@Slf4j
public class RejectProductHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ProductApplicationServiceV1 productApplicationService;

  public RejectProductHandler(){
    this(PlatformWiring.productApplicationService());
  }

  public RejectProductHandler(ProductApplicationServiceV1 productApplicationService){
    this.productApplicationService = productApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) ?占쎄컙 痢≪젙
    long t0 = System.nanoTime();

    // 2) sub 추출
    var httpRequest = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(httpRequest);
    try {
      // 3) ?占쏀뭹 ?占쎌씤 id 異붿텧
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 4) ?占쏀뭹 ?占쎌씤 ?占쎌껌
      ApproveRejectProductResponse response = productApplicationService.approveOrReject(
          ProductApiConverter.toApproveRejectRequest(sub, id, false));

      // 5) 理쒖쥌 ?占쎈떟
      StandardResponse<ApproveRejectProductResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalStateException ise) {
      return ApiErrorResponses.serverError(
          ErrorCode.INVALID_JSON.getCode(), ise.getMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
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

