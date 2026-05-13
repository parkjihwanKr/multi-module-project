package com.memecommerce.product.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto.UpdateOneDto;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PatchProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ProductApplicationServiceV1 productApplicationService;
  public PatchProductHandler(){
    this(PlatformWiring.productApplicationService());
  }

  public PatchProductHandler(ProductApplicationServiceV1 productApplicationService){
    this.productApplicationService = productApplicationService;
  }
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    long t0 = System.nanoTime();
    String requestId = context.getAwsRequestId();

    try {
      // 1) ?�증
      ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);
      String userSub = AuthClaims.extractSub(req);
      if (userSub == null || userSub.isBlank()) {
        return ApiErrorResponses.forbidden("UNAUTHORIZED", "로그?�이 ?�요?�니??", t0);
      }

      // 2) path?�서 productId 추출
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("id")).map(String::trim).orElse("");
      if (productId.isBlank()) {
        return ApiErrorResponses.badRequest("INVALID_PATH", "?�품 ID가 ?�습?�다.", t0);
      }

      // 3) Body ?�싱
      UpdateOneDto dto
          = OM.readValue(req.body(), UpdateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);
      }

      UpdateProductResult productResult
          = productApplicationService.update(
              ProductApiConverter.toUpdateCommand(dto, productId, userSub));

      ProductView view = ProductApiConverter.toView(productResult);
      StandardResponse<ProductView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, requestId);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (NoSuchElementException e) {
      return ApiErrorResponses.notFound("NOT_FOUND", e.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("INTERNAL_ERROR", e.getMessage(), t0);
    }
  }

  private static String joinMessages(Set<ConstraintViolation<UpdateOneDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
