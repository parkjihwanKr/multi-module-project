package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import com.memecommerce.product.port.usecase.response.GetSummarizedProductResponse;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "get-summarized-products-adapters"
// Route Path :
//   GET /v1/products/summarized?cursor=xxx&size=20&status=ON_SALE&mine=true
@Slf4j
public class GetSummarizedProductListHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final ProductApplicationServiceV1 productApplicationService;

  public GetSummarizedProductListHandler() {
    this(PlatformWiring.productApplicationService());
  }

  public GetSummarizedProductListHandler(ProductApplicationServiceV1 productApplicationService) {
    this.productApplicationService = Objects.requireNonNull(productApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    var httpRequest = new ApiGwV2RequestAdapter(event);
    long t0 = System.nanoTime();
    String sub = AuthClaims.extractSub(httpRequest);

    try {
      // 1) Product ?占쎌빟 由ъ뒪??議고쉶???占쎌껌 議곕┰
      GetSummarizedProductPageRequest request = GetSummarizedProductPageRequest.of(
          sub,
          httpRequest.queryParam(PageQueryParamNames.CURSOR),
          httpRequest.queryParam(PageQueryParamNames.SIZE),
          httpRequest.queryParam(PageQueryParamNames.MINE),
          httpRequest.queryParam(PageQueryParamNames.STATUS),
          httpRequest.queryParam("index"),
          httpRequest.queryParam("asc"),
          httpRequest.queryParam("statusPrefix"),
          httpRequest.queryParam("name"),
          httpRequest.queryParam("namePrefix"),
          httpRequest.queryParam("priceFrom"),
          httpRequest.queryParam("priceTo"),
          httpRequest.queryParam("createdFrom"),
          httpRequest.queryParam("createdTo"),
          httpRequest.queryParam("updatedFrom"),
          httpRequest.queryParam("updatedTo"));

      // 2) 怨듯넻 ?占쎌씠吏 ?占쎈떟 議고쉶
      PageResult<GetSummarizedProductResponse> response =
          productApplicationService.getSummarizedProductPage(request);

      // 3) 반환
      StandardResponse<PageResult<GetSummarizedProductResponse>> payload =
          StandardResponse.ok(response);

      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (SecurityException forbidden) {
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), forbidden.getMessage(), t0);
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), bad.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}

