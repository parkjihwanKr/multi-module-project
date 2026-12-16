package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.meme.api.converter.MemeApiConverter;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.usecase.request.GetMemeListRequest;
import com.memecommerce.meme.port.usecase.response.GetMemeListResponse;
import com.memecommerce.meme.wiring.MemeWiring;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-memes-adapters-${DeployEnv}
// Route Path :
// - GET /v1/memes?status=ACTIVE&order=latest&cursor=...&size=20
// - GET /v1/memes?status=ACTIVE&order=oldest&cursor=...&size=20

@Slf4j
public class GetMemeListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeApplicationServiceV1 applicationService;

  public GetMemeListHandler() {
    this(MemeWiring.applicationService());
  }

  public GetMemeListHandler(MemeApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      if ("OPTIONS".equalsIgnoreCase(httpRequest.method())) {
        return ApiSuccessResponses.noContents(
            startedAtNanos, (context == null ? null : context.getAwsRequestId()));
      }

      // 1) QueryStringParameters
      String cursor = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.CURSOR));
      int size =
          PageRequest.parseIntOrClamp(
              httpRequest.queryParam(PageQueryParamNames.SIZE),
              PageRequestDefaults.DEFAULT_SIZE,
              PageRequestDefaults.MIN_SIZE,
              PageRequestDefaults.MAX_SIZE);

      String status = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.STATUS));
      String orderBy = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.ORDER));
      Boolean allowDerivative =
          optionalBoolean(httpRequest.queryParam("allowDerivative"), "allowDerivative");
      Boolean allowCommercialUse =
          optionalBoolean(httpRequest.queryParam("allowCommercialUse"), "allowCommercialUse");

      GetMemeListRequest memeRequest =
          MemeApiConverter.toGetListRequest(
              status, orderBy, PageRequest.of(size, cursor), allowDerivative, allowCommercialUse);
      PageResult<GetMemeListResponse> filteredMemePageResult =
          applicationService.findList(memeRequest);
      StandardResponse<PageResult<GetMemeListResponse>> payload =
          StandardResponse.ok(filteredMemePageResult);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("failed to get meme list", exception);
      return ApiErrorResponses.serverError(
          "INTERNAL_SERVER_ERROR", "밈 목록 조회 오류가 발생했습니다.", startedAtNanos);
    }
  }

  private static Boolean optionalBoolean(String value, String fieldName) {
    String normalized = PageRequest.trimToNull(value);
    if (normalized == null) {
      return null;
    }
    if ("true".equalsIgnoreCase(normalized)) {
      return true;
    }
    if ("false".equalsIgnoreCase(normalized)) {
      return false;
    }
    throw new IllegalArgumentException(fieldName + "은 true 또는 false여야 합니다.");
  }
}
