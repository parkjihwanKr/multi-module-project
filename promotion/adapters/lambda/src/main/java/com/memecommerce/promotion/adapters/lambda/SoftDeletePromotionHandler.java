package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.contract.app.DeletePromotionApplicationServiceV1;
import com.memecommerce.promotion.wiring.PromotionWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : soft-delete-promotion-adapters
// Route Path : PATCH /v1/promotions/{id}/soft-delete
@Slf4j
public class SoftDeletePromotionHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final DeletePromotionApplicationServiceV1 applicationService;

  public SoftDeletePromotionHandler() {
    this(PromotionWiring.deleteApplicationService());
  }

  public SoftDeletePromotionHandler(DeletePromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 1) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      applicationService.softDeleteOrRestore(
          PromotionApiConverter.toSoftDeleteOrRestoreRequest(sub, id, false));
      return ApiSuccessResponses.ok(
          null, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 오류가 발생했습니다.", startedAtNanos);
    }
  }
}
