package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogItemResponse;
import com.memecommerce.commerce.catalog.wiring.CatalogWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Lambda Func name : get-commerce-catalog-item-adapters
// Route Path : GET /v1/commerce-catalogs/my/{id}
public class GetCommerceCatalogItemHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final CommerceCatalogApplicationServiceV1 applicationService;

  public GetCommerceCatalogItemHandler() {
    this(CatalogWiring.applicationService());
  }

  public GetCommerceCatalogItemHandler(CommerceCatalogApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    var jvmBefore = CatalogJvmDiagnostics.start(context);
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      if ("OPTIONS".equalsIgnoreCase(httpRequest.method())) {
        return ApiSuccessResponses.noContents(
            startedAtNanos, (context == null ? null : context.getAwsRequestId()));
      }

      // 1) Route Path id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }

      // 2) 상품 카탈로그 요청/응답
      GetCommerceCatalogItemResponse response = applicationService.getItem(id);

      // 3) 공통 응답
      StandardResponse<GetCommerceCatalogItemResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    } finally {
      CatalogJvmDiagnostics.finish(context, jvmBefore);
    }
  }
}
