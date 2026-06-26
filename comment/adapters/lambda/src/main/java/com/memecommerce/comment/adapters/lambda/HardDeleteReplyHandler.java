package com.memecommerce.comment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.comment.api.converter.CommentApiConverter;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;

/*
 * Route Path : DELETE /v1/comments/{commentId}/replies/{id}
 * Lambda Func name : hard-delete-reply-handler
 * */
public class HardDeleteReplyHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ReplyApplicationServiceV1 replyApplicationService;

  public HardDeleteReplyHandler(){
    this(PlatformWiring.replyApplicationService());
  }

  public HardDeleteReplyHandler(ReplyApplicationServiceV1 replyApplicationService){
    this.replyApplicationService = replyApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      // 1) jwt token 안에서 sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);
      String role = AuthClaims.extractRole(httpRequest);

      // 2) QueryStringParam id 추출
      String commentId = GatewayRequestParams.requirePathParam(httpRequest, "commentId");
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 3) 댓글 삭제 요청
      replyApplicationService.hardDelete(
          CommentApiConverter.toHardDeleteReplyRequest(commentId, id, sub, role));

      // 4) 최종 응답
      return ApiSuccessResponses.ok(
          "성공적으로 댓글을 삭제하였습니다.", t0, context.getAwsRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "SERVER-ERROR", t0);
    }
  }

}
