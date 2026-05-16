package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

// Lambda Func name : soft-delete-orders-adapters
// Route Path : PATCH /v1/orders/{id}/soft-delete

/**
 * 二쇰Ц???占쎈즺???占쏀깭??二쇰Ц??'?占쏀봽????占쏙옙'?占쎈뒗 硫붿꽌??
 * */
@Slf4j
public class SoftDeleteOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final OrderApplicationServiceV2 orderApplicationService;

  public SoftDeleteOrderHandler (OrderApplicationServiceV2 orderApplicationService){
    this.orderApplicationService = orderApplicationService;
  }

  public SoftDeleteOrderHandler(){
    this(PlatformWiring.orderApplicationService());
  }
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    // 2) sub 추출
    String sub = AuthClaims.extractSub(httpRequest);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", t0);

    try {
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      orderApplicationService.softDeleteOrRestore(
          OrderApiConverter.toDeleteRestoreRequest(id, sub, true));

      return ApiSuccessResponses.noContents(t0, context.getAwsRequestId());
    } catch (IllegalStateException ise) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), ise.getMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (ConditionalCheckFailedException e) {
      return ApiErrorResponses.conflict("ORDER_ALREADY_PROCESSED", e.getMessage(), t0);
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

