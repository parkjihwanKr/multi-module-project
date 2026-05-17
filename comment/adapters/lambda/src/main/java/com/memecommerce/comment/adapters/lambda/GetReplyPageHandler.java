package com.memecommerce.comment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.comment.api.converter.CommentApiConverter;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.port.usecase.response.GetReplyPageResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;

public class GetReplyPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final ReplyApplicationServiceV1 replyApplicationService;

  public GetReplyPageHandler() {
    this(PlatformWiring.replyApplicationService());
  }

  public GetReplyPageHandler(ReplyApplicationServiceV1 replyApplicationService) {
    this.replyApplicationService = replyApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 필요합니다.", t0);
      }
      String role = AuthClaims.extractRole(httpRequest);

      String commentId = GatewayRequestParams.requirePathParam(httpRequest, "commentId");
      PageRequest pageRequest = pageRequest(httpRequest);

      PageResult<GetReplyPageResponse> responsePage =
          replyApplicationService.getPage(
              CommentApiConverter.toGetReplyPageRequest(commentId, sub, role, pageRequest));

      StandardResponse<PageResult<GetReplyPageResponse>> payload =
          StandardResponse.ok(responsePage);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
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

  private static PageRequest pageRequest(ApiGwV2RequestAdapter request) {
    String cursor = request.queryParam(PageQueryParamNames.CURSOR);
    int size = PageRequest.parseIntOrClamp(
        request.queryParam(PageQueryParamNames.SIZE),
        PageRequestDefaults.DEFAULT_SIZE,
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);
    return PageRequest.of(size, cursor);
  }
}
