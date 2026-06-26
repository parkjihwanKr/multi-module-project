package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.memecommerce.commerce.catalog.outbox.wiring.CommerceCatalogOutboxWiring;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.notification.wiring.NotificationWiring;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
import com.memecommerce.product.wiring.ProductWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.util.NoSuchElementException;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : "soft-delete-product-adapters"
// Route Path : PATCH /v1/products/{id}/soft-delete
@Slf4j
public class SoftDeleteProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ProductApplicationServiceV1 productApplicationService;

  public SoftDeleteProductHandler(){
    this(ProductWiring.productApplicationService(
        UserExportWiring.useOutboundPort(),
        FileExportWiring.outboundPort(),
        NotificationWiring.commandOutboundPort(),
        InventoryWiring.inventoryQueryOutboundPort(),
        CommerceCatalogOutboxWiring.outboundPort()
    ));
  }

  public SoftDeleteProductHandler(ProductApplicationServiceV1 productApplicationService){
    this.productApplicationService = productApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var req = new ApiGwV2RequestAdapter(event);
    String userSub = AuthClaims.extractSub(req);
    try {
      String id = GatewayRequestParams.requirePathParam(req, "id");

      // 1) ?�품 ??��
      productApplicationService.softDeleteOfRestore(
          ProductApiConverter.toDeleteRequest(id, userSub, true));

      // 2) ?�품 ??��???�???�답�?
      return ApiSuccessResponses.noContents(t0, event.getRequestContext().getRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (NoSuchElementException nee) {
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0);
    }
  }
}
