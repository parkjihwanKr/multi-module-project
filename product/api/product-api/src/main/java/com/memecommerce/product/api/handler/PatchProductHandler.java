package com.memecommerce.product.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.BaseException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.adapters.core.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.core.response.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.core.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.api.dto.ProductRequestDto.UpdateOneDto;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.usecase.result.UpdateProductResult;
import com.memecommerce.product.wiring.ProductWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

@Slf4j
public class PatchProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ProductApplicationServiceV1 productApplicationService
      = ProductWiring.productApplicationService();
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build()
      .registerModule(new JavaTimeModule());
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context) {

    long t0 = System.nanoTime();
    String requestId = context.getAwsRequestId();

    try {
      // 1) 인증
      ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);
      String userSub = AuthClaims.extractSub(req);
      if (userSub == null || userSub.isBlank()) {
        return ApiErrorResponses.forbidden("UNAUTHORIZED", "로그인이 필요합니다.", t0);
      }

      // 2) path에서 productId 추출
      String productId = Optional.ofNullable(event.getPathParameters())
          .map(m -> m.get("id")).map(String::trim).orElse("");
      if (productId.isBlank()) {
        return ApiErrorResponses.badRequest("INVALID_PATH", "상품 ID가 없습니다.", t0);
      }

      // 3) Body 파싱
      ProductRequestDto.UpdateOneDto dto
          = OM.readValue(req.body(), ProductRequestDto.UpdateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);
      }

      UpdateProductResult productResult
          = productApplicationService.update(
              ProductApiConverter.toUpdateCommand(dto));

      ProductView view = ProductApiConverter.toView(productResult);
      StandardResponse<ProductView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, requestId);
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", e.getMessage(), t0);
    } catch (NoSuchElementException e) {
      return ApiErrorResponses.notFound("NOT_FOUND", e.getMessage(), t0);
    } catch (ConditionalCheckFailedException ccfe) {
      return ApiErrorResponses.conflict(
          "VERSION_CONFLICT", "다른 수정이 먼저 저장되었습니다. 화면을 새로고침 후 다시 시도하세요.", t0);
    } catch (BaseException be) {
      String errorCode = be.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode), errorCode, be.getMessage(), t0);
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
