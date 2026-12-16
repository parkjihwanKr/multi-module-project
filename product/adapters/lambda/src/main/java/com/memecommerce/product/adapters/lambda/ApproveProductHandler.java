package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.response.ApproveRejectProductResponse;
import com.memecommerce.product.wiring.ProductWiring;
import java.util.Objects;

// Lambda 함수명: "approve-product-adapters"
// 요청 경로: PATCH /v1/products/{id}/approve
public class ApproveProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ApproveRejectProductApplicationServiceV1 applicationService;

  public ApproveProductHandler() {
    this(ProductWiring.approveRejectProductApplicationService());
  }

  public ApproveProductHandler(ApproveRejectProductApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 3) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 4) 승인 대상 상품 id를 QueryString에서 추출한다.
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 5) 상품 승인 요청 객체를 생성하고 ApplicationService에 위임한다.
      ApproveRejectProductResponse response =
          applicationService.approveOrReject(
              ProductApiConverter.toApproveRejectRequest(sub, id, true));

      // 6) 상품 승인 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<ApproveRejectProductResponse> payload = StandardResponse.ok(response);

      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));

    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}
