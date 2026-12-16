package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.contract.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.wiring.ProductWiring;
import java.util.NoSuchElementException;
import java.util.Objects;

// Lambda 함수명: "soft-delete-product-adapters"
// 요청 경로: PATCH /v1/products/{id}/soft-delete
public class SoftDeleteProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final DeleteProductApplicationServiceV1 applicationService;

  public SoftDeleteProductHandler() {
    this(ProductWiring.deleteProductApplicationService());
  }

  public SoftDeleteProductHandler(DeleteProductApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var req = new ApiGwV2RequestAdapter(event);
      String userSub = AuthClaims.extractSub(req);

      String id = GatewayRequestParams.requirePathParam(req, "id");

      applicationService.softDeleteOfRestore(
          ProductApiConverter.toDeleteRequest(id, userSub, true));

      return ApiSuccessResponses.noContents(
          startedAtNanos, event.getRequestContext().getRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (NoSuchElementException exception) {
      return ApiErrorResponses.notFound("NOT_FOUND", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}
