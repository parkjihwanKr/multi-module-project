package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.contract.app.OrderApplicationServiceV2;
import com.memecommerce.order.wiring.OrderWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

// Lambda Func name : soft-delete-orders-adapters
// Route Path : PATCH /v1/orders/{id}/soft-delete

@Slf4j
public class SoftDeleteOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final OrderApplicationServiceV2 applicationService;
  public SoftDeleteOrderHandler(OrderApplicationServiceV2 applicationService) {
    this.applicationService = applicationService;
  }

  public SoftDeleteOrderHandler() {
    this(OrderWiring.applicationService(
        null, null,
        null, null,
        null, null,
        null, null,
        null, null, null));
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      applicationService.softDeleteOrRestore(
          OrderApiConverter.toDeleteRestoreRequest(id, sub, true));

      return ApiSuccessResponses.noContents(t0, context.getAwsRequestId());
    } catch (IllegalStateException ise) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), ise.getMessage(), t0);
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

