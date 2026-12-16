package com.memecommerce.product.adapters.lambda.query;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memcommerce.product.wiring.query.ProductQueryWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.contract.usecase.response.GetProductSummaryResponse;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda 함수명: "get-product-summary-page-adapters"
// 요청 경로: GET /v1/products/summarized?cursor=xxx&size=20&status=ON_SALE&mine=true
@Slf4j
public class GetProductSummaryPageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final GetProductApplicationServiceV1 applicationService;

  public GetProductSummaryPageHandler() {
    this(ProductQueryWiring.applicationService());
  }

  public GetProductSummaryPageHandler(GetProductApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      // 1) API Gateway 요청을 공통 요청 어댑터로 변환한다.
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 2) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.

      // 3) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 4) Product 요약 목록 조회에 필요한 QueryString 파라미터를 추출한다.
      String cursor = httpRequest.queryParam(PageQueryParamNames.CURSOR);
      String sizeRaw = httpRequest.queryParam(PageQueryParamNames.SIZE);
      String mineRaw = httpRequest.queryParam(PageQueryParamNames.MINE);
      String statusRaw = httpRequest.queryParam(PageQueryParamNames.STATUS);
      String categoriesRaw = httpRequest.queryParam("categories");
      String tagsRaw = httpRequest.queryParam("tags");

      String indexRaw = httpRequest.queryParam("index");
      String ascRaw = httpRequest.queryParam("asc");
      String statusPrefixRaw = httpRequest.queryParam("statusPrefix");
      String nameRaw = httpRequest.queryParam("name");
      String namePrefixRaw = httpRequest.queryParam("namePrefix");
      String priceFromRaw = httpRequest.queryParam("priceFrom");
      String priceToRaw = httpRequest.queryParam("priceTo");
      String createdFromRaw = httpRequest.queryParam("createdFrom");
      String createdToRaw = httpRequest.queryParam("createdTo");
      String updatedFromRaw = httpRequest.queryParam("updatedFrom");
      String updatedToRaw = httpRequest.queryParam("updatedTo");

      // 5) 요청 size가 없으면 기본 페이지 크기를 사용한다.
      int size = PageRequestDefaults.DEFAULT_SIZE;
      if (sizeRaw != null && !sizeRaw.isBlank()) {
        size = Integer.parseInt(sizeRaw.trim());
      }

      // 6) DynamoDB 커서 기반 페이지 요청 객체를 생성한다.
      PageRequest pageRequest = PageRequest.of(size, cursor);

      // 7) Product 요약 목록 조회 요청 객체를 조립한다.
      GetProductSummaryPageRequest request =
          GetProductSummaryPageRequest.of(
              sub,
              pageRequest.getCursor(),
              String.valueOf(pageRequest.getSize()),
              mineRaw,
              statusRaw,
              indexRaw,
              ascRaw,
              statusPrefixRaw,
              nameRaw,
              namePrefixRaw,
              priceFromRaw,
              priceToRaw,
              createdFromRaw,
              createdToRaw,
              updatedFromRaw,
              updatedToRaw,
              categoriesRaw,
              tagsRaw);

      // 8) Product 요약 목록 페이지 조회를 ApplicationService에 위임한다.
      PageResult<GetProductSummaryResponse> response = applicationService.getSummaryPage(request);

      // 9) Product 요약 목록 조회 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<PageResult<GetProductSummaryResponse>> payload =
          StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));

    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (SecurityException exception) {
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), exception.getMessage(), startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error(
          "Product summary page query failed. requestId={}",
          context == null ? null : context.getAwsRequestId(),
          exception);

      // 10) Product 요약 목록 조회 처리 중 발생한 예외를 ServerError 응답으로 변환한다.
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "Product 요약 목록 조회 중 오류가 발생했습니다.", startedAtNanos);
    }
  }
}
