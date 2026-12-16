package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.api.converter.CatalogPolicyViolationApiConverter;
import com.memecommerce.commerce.catalog.port.app.MarkCommerceCatalogPolicyViolationApplicationServiceV1;
import com.memecommerce.commerce.catalog.wiring.CatalogWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.Objects;

// Route Path: PATCH /v1/commerce-catalogs/{id}/policy-violation
// Lambda Func name: mark-commerce-catalog-policy-violation-adapters-{DeployEnv}
public final class MarkCommerceCatalogPolicyViolationHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final MarkCommerceCatalogPolicyViolationApplicationServiceV1 applicationService;
  public MarkCommerceCatalogPolicyViolationHandler() {
    this(CatalogWiring.moderationApplicationService());
  }

  public MarkCommerceCatalogPolicyViolationHandler(
      MarkCommerceCatalogPolicyViolationApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAt = System.nanoTime();
    try {
      var http = new ApiGwV2RequestAdapter(event);

      // 1) 검증된 인증 컨텍스트에서만 사용자와 역할을 추출한다.
      String sub = AuthClaims.extractSub(http);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            "COMMERCE-CATALOG-ADMIN-REQUIRED",
            "관리자 권한이 필요합니다.",
            startedAt);

      // 2) API converter를 통해 요청 계약으로 전달한다.
      var request = CatalogPolicyViolationApiConverter.toRequest(
          GatewayRequestParams.requirePathParam(http, "id"), sub, AuthClaims.extractRole(http));
      var response = applicationService.markPolicyViolation(request);
      return ApiSuccessResponses.ok(StandardResponse.ok(response), startedAt, context == null ? null : context.getAwsRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAt);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("COMMERCE-CATALOG-INVALID-REQUEST", exception.getMessage(), startedAt);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAt);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAt);
    }
  }
}
