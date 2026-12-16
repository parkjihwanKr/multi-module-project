package com.memecommerce.comment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.comment.api.converter.CommentApiConverter;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.wiring.CommentWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

/*
 * 라우트 경로 : PATCH /v1/comments/{commentId}/replies/{id}/soft-delete
 * 람다 함수명 : soft-delete-reply-adapters
 */
public class SoftDeleteReplyHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final ReplyApplicationServiceV1 applicationService;

  public SoftDeleteReplyHandler() {
    this(CommentWiring.replyApplicationService());
  }

  public SoftDeleteReplyHandler(ReplyApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 요청 처리 시간 측정 시작
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway 요청 어댑터 생성
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 3) 인증 사용자 sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 4) 인증 사용자 role 추출
      String role = AuthClaims.extractRole(httpRequest);

      // 5) 부모 댓글 아이디 추출
      String commentId = GatewayRequestParams.requirePathParam(httpRequest, "commentId");

      // 6) 삭제 대상 답글 아이디 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 7) 답글 softDelete 요청 변환 후 ApplicationService 호출
      applicationService.softDelete(
          CommentApiConverter.toSoftDeleteReplyRequest(id, commentId, sub, role));

      // 8) 답글 softDelete 성공 응답 반환
      return ApiSuccessResponses.ok(
          "답글이 삭제되었습니다.", startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      // 9) 도메인/비즈니스 예외를 HTTP 응답으로 변환
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      // 10) 예상하지 못한 서버 예외 응답 반환
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "서버 오류가 발생했습니다.", startedAtNanos);
    }
  }
}
