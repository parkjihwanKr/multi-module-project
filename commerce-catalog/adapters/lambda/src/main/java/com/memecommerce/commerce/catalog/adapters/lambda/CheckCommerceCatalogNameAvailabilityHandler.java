package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.wiring.CatalogWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Lambda Func name : "check-commerce-catalog-name-availability-adapters"
// Route Path : GET /v1/commerce-catalogs/name/duplicate?name=name
public class CheckCommerceCatalogNameAvailabilityHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final CommerceCatalogApplicationServiceV1 applicationService;

  public CheckCommerceCatalogNameAvailabilityHandler() {
    this(CatalogWiring.applicationService());
  }

  public CheckCommerceCatalogNameAvailabilityHandler(
      CommerceCatalogApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);

      // 1) jwt token 안에서 sub 추출
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", startedAtNanos);

      // 2) 상품명 query string 추출
      String name = GatewayRequestParams.requireQueryParam(req, "name");

      // 3) 상품 명 체크
      applicationService.checkDuplicateName(name);
      return ApiSuccessResponses.ok(
          "해당 상품명을 사용할 수 있습니다.",
          startedAtNanos,
          (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(null, null, startedAtNanos);
    }
  }
}
