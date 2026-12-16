package com.memecommerce.mypage.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.mypage.contract.app.MyPageApplicationServiceV1;
import com.memecommerce.mypage.contract.usecase.request.GetMyPageRequest;
import com.memecommerce.mypage.contract.usecase.response.GetMyPageResponse;
import com.memecommerce.mypage.wiring.MyPageWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

/** GET /v1/my-page — 인증된 사용자의 마이페이지 조회 */
public class GetMyPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MyPageApplicationServiceV1 applicationService;

  public GetMyPageHandler(MyPageApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public GetMyPageHandler() {
    this(MyPageWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      // 1) 인증된 사용자 식별자 추출
      var httpRequest = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 2) 프로필, 요약 수, 최근 주문 조회
      GetMyPageResponse response = applicationService.getMyPage(GetMyPageRequest.of(sub));
      // 3) 표준 성공 응답 반환
      StandardResponse<GetMyPageResponse> payload = StandardResponse.ok(response);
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
      if (context != null && context.getLogger() != null) {
        context.getLogger().log("마이페이지 조회 실패: " + exception.getClass().getSimpleName());
      }
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "마이페이지 조회 중 오류가 발생했습니다.", startedAtNanos);
    }
  }
}
