package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.post.api.converter.PostApiConverter;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.wiring.PostWiring;
import java.util.Objects;

public class RestorePostHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PostApplicationServiceV1 applicationService;

  public RestorePostHandler() {
    this(PostWiring.applicationService());
  }

  public RestorePostHandler(PostApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 요청 처리 시간을 측정하기 위한 시작 시각 기록
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway V2 이벤트를 공통 HTTP 요청 어댑터로 변환
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 3) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 4) Route Path id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 5) SoftDelete/Restore 요청 - softDelete -> true / Restore -> false
      applicationService.softDeleteOrRestore(
          PostApiConverter.toSoftDeleteOrRestorePostRequest(id, sub, false));

      // 6) 생성 결과를 표준 응답으로 감싸서 성공 응답 반환
      return ApiSuccessResponses.ok(
          "게시글 삭제를 취소하셨습니다.", startedAtNanos, event.getRequestContext().getRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(ErrorCode.SERVER_ERROR.getCode(), "에러", startedAtNanos);
    }
  }
}
