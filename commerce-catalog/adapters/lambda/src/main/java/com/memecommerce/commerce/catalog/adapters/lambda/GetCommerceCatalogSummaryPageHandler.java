package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.api.converter.CommerceCatalogApiConverter;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogSummaryResponse;
import com.memecommerce.commerce.catalog.wiring.CatalogWiring;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Lambda Func name : get-my-commerce-catalog-summary-page-adapters
// Route Path : GET /v1/commerce-catalogs/my?type="ALL"&category="DIGITAL"&tags="DAILY,GIFT"&status="ON_SALE"&cursor=xxx&size=20
// status : ON_SALE, COMING_SOON 등 CommerceCatalogStatus 코드
// type : ALL, PRODUCT, MEME_EMOJI, EMOJI. EMOJI_ITEM 가능
public class GetCommerceCatalogSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final CommerceCatalogApplicationServiceV1 catalogApplicationService;

  public GetCommerceCatalogSummaryPageHandler() {
    this(CatalogWiring.applicationService());
  }

  public GetCommerceCatalogSummaryPageHandler(CommerceCatalogApplicationServiceV1 catalogApplicationService) {
    this.catalogApplicationService = Objects.requireNonNull(catalogApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();

    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      if ("OPTIONS".equalsIgnoreCase(httpRequest.method())) {
        return ApiSuccessResponses.noContents(t0, context.getAwsRequestId());
      }

      String type = GatewayRequestParams.requireQueryParam(httpRequest, "type");
      String category = GatewayRequestParams.queryParamOrEmpty(httpRequest, "category");
      String tags = GatewayRequestParams.queryParamOrEmpty(httpRequest, "tags");
      String status = GatewayRequestParams.queryParamOrEmpty(httpRequest, "status");
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            t0);
      }

      String cursor = GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.CURSOR);
      int size = PageRequest.parseIntOrClamp(
          GatewayRequestParams.queryParamOrEmpty(httpRequest, PageQueryParamNames.SIZE),
          PageRequestDefaults.DEFAULT_SIZE,
          PageRequestDefaults.MIN_SIZE,
          PageRequestDefaults.MAX_SIZE);
      PageRequest pageRequest = PageRequest.of(size, cursor);

      PageResult<GetCommerceCatalogSummaryResponse> responsePage =
          catalogApplicationService.getSummaryPage(
              CommerceCatalogApiConverter.toGetSummaryRequest(
                  pageRequest,
                  type,
                  status,
                  category,
                  CommerceCatalogApiConverter.toCatalogTagCodes(tags),
                  true,
                  sub));
      StandardResponse<PageResult<GetCommerceCatalogSummaryResponse>> payload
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
          ErrorCode.BAD_REQUEST.getCode(), "이커머스 통합 페이지 요청을 하지 못했습니다.", t0);
    }
  }

}
