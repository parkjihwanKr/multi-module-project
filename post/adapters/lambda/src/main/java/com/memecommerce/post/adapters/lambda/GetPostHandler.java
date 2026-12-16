package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.post.api.converter.PostApiConverter;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.response.GetPostResponse;
import com.memecommerce.post.wiring.PostWiring;
import java.util.Objects;

/*
 * Lambda function: get-post-adapters
 * Route path: GET /v1/posts/{id}
 */
public class GetPostHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final PostApplicationServiceV1 applicationService;

  public GetPostHandler() {
    this(PostWiring.applicationService());
  }

  public GetPostHandler(PostApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      // 1) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      String role = AuthClaims.extractRole(httpRequest);
      PageRequest commentPageRequest = commentPageRequest(httpRequest);

      GetPostResponse response =
          applicationService.get(
              PostApiConverter.toGetPostRequest(id, sub, role, commentPageRequest));

      StandardResponse<GetPostResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, event.getRequestContext().getRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "Server error", startedAtNanos);
    }
  }

  private static PageRequest commentPageRequest(ApiGwV2RequestAdapter request) {
    String cursor = request.queryParam(PageQueryParamNames.CURSOR);
    int size =
        PageRequest.parseIntOrClamp(
            request.queryParam(PageQueryParamNames.SIZE),
            100,
            PageRequestDefaults.MIN_SIZE,
            PageRequestDefaults.MAX_SIZE);
    return PageRequest.of(size, cursor);
  }
}
