package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.api.converter.CommerceCatalogApiConverter;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.response.GetEmojiItemSummaryResponse;
import com.memecommerce.commerce.catalog.wiring.CatalogWiring;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Lambda Func name : get-my-emoji-item-summary-page-adapters
// Route Path : GET /v1/commerce-catalogs/emoji-items?cursor=xxx&size=20
// type : EMOJI_ITEM만 가능 -  Emoji/MemeEmoji 통합으로 가능함.
public class GetMyEmojiItemSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final CommerceCatalogApplicationServiceV1 catalogApplicationService;

  public GetMyEmojiItemSummaryPageHandler() {
    this(CatalogWiring.applicationService());
  }

  public GetMyEmojiItemSummaryPageHandler(CommerceCatalogApplicationServiceV1 catalogApplicationService) {
    this.catalogApplicationService = Objects.requireNonNull(catalogApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      String sub = AuthClaims.extractSub(httpRequest);

      String cursor = GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.CURSOR);
      int size = PageRequest.parseIntOrClamp(
          GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.SIZE),
          PageRequestDefaults.DEFAULT_SIZE,
          PageRequestDefaults.MIN_SIZE,
          PageRequestDefaults.MAX_SIZE);
      PageRequest pageRequest = PageRequest.of(size, cursor);

      PageResult<GetEmojiItemSummaryResponse> responsePage =
          catalogApplicationService.getEmojiItemSummaryPage(
              CommerceCatalogApiConverter.toGetEmojiItemSummaryRequest(pageRequest, sub));
      StandardResponse<PageResult<GetEmojiItemSummaryResponse>> payload
          = StandardResponse.ok(responsePage);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), e.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "이커머스 통합 페이지 요청을 하지 못 했습니다.", t0);
    }
  }
}

