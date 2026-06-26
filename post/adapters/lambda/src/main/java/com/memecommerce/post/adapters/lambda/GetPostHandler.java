package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.post.api.converter.PostApiConverter;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.response.GetPostResponse;

/*
 * Lambda function: get-post-adapters
 * Route path: GET /v1/posts/{id}
 */
public class GetPostHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PostApplicationServiceV1 postApplicationService;

  public GetPostHandler() {
    this(PlatformWiring.postApplicationService());
  }

  public GetPostHandler(PostApplicationServiceV1 postApplicationService) {
    this.postApplicationService = postApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      String role = AuthClaims.extractRole(httpRequest);
      PageRequest commentPageRequest = commentPageRequest(httpRequest);

      GetPostResponse response = postApplicationService.get(
          PostApiConverter.toGetPostRequest(id, sub, role, commentPageRequest));

      StandardResponse<GetPostResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, t0, event.getRequestContext().getRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "Server error", t0);
    }
  }

  private static PageRequest commentPageRequest(ApiGwV2RequestAdapter request) {
    String cursor = request.queryParam(PageQueryParamNames.CURSOR);
    int size = PageRequest.parseIntOrClamp(
        request.queryParam(PageQueryParamNames.SIZE),
        100,
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);
    return PageRequest.of(size, cursor);
  }
}
