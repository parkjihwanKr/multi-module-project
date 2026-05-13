package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.meme.api.converter.MemeApiConverter;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.usecase.request.GetMemeListRequest;
import com.memecommerce.meme.port.usecase.response.GetMemeListResponse;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : get-memes-adapters-${DeployEnv}
// Route Path :
// - GET /v1/memes?status=ACTIVE&order=latest&cursor=...&size=20
// - GET /v1/memes?status=ACTIVE&order=oldest&cursor=...&size=20
// - opt filters : '가?�다 ?? ?�렬 (??존재), '최신??(??존재),
@Slf4j
public class GetMemeListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeApplicationServiceV1 memeApplicationService;

  public GetMemeListHandler() {
    this(PlatformWiring.memeApplicationService());
  }

  public GetMemeListHandler(MemeApplicationServiceV1 memeApplicationService){
    this.memeApplicationService = Objects.requireNonNull(memeApplicationService);
  }
  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    var httpRequest = new ApiGwV2RequestAdapter(event);
    long t0 = System.nanoTime();
    try{
      // 2) QueryStringParameters ?�싱 (cursor 기반)
      String cursor = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.CURSOR));
      int size = PageRequest.parseIntOrClamp(
          httpRequest.queryParam(PageQueryParamNames.SIZE),
          PageRequestDefaults.DEFAULT_SIZE,
          PageRequestDefaults.MIN_SIZE,
          PageRequestDefaults.MAX_SIZE);

      String status = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.STATUS));
      String orderBy = PageRequest.trimToNull(httpRequest.queryParam(PageQueryParamNames.ORDER));

      GetMemeListRequest memeRequest =
          MemeApiConverter.toGetListRequest(status, orderBy, PageRequest.of(size, cursor));
      PageResult<GetMemeListResponse> filteredMemePageResult
          = memeApplicationService.findList(memeRequest);
      StandardResponse<PageResult<GetMemeListResponse>> payload
          = StandardResponse.ok(filteredMemePageResult);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      log.error("failed to get meme list", e);
      return ApiErrorResponses.serverError(
          "INTERNAL_SERVER_ERROR", "�?목록 조회 �??�류가 발생?�습?�다.", t0);
    }
  }
}
