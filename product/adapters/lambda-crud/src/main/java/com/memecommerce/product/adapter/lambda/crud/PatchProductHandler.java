package com.memecommerce.product.adapter.lambda.crud;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto.PatchOneDto;
import com.memecommerce.product.contract.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.response.PatchProductResponse;
import com.memecommerce.product.wiring.crud.ProductCrudWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Lambda 함수명: "patch-product-adapters"
// 요청 경로: PATCH /v1/products/{id}
@Slf4j
public class PatchProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  private final PatchProductApplicationServiceV1 applicationService;

  public PatchProductHandler() {
    this(ProductCrudWiring.patchApplication());
  }

  public PatchProductHandler(PatchProductApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {

    long startedAtNanos = System.nanoTime();
    try {
      String requestId = (context == null ? null : context.getAwsRequestId());

      // 1) 인증 정보 확인
      ApiGwV2RequestAdapter req = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(req);
      validateAccess(sub);

      // 2) Route Path id 추출
      String id = GatewayRequestParams.requirePathParam(req, "id");

      // 3) 요청 Body 파싱 및 검증
      PatchOneDto dto = MAPPER.readValue(req.body(), PatchOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), startedAtNanos);
      }

      // 4) 상품 수정 요청 처리
      PatchProductResponse response =
          applicationService.patch(ProductApiConverter.toPatchRequest(dto, id, sub));

      StandardResponse<PatchProductResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, startedAtNanos, requestId);
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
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

  private static String joinMessages(Set<ConstraintViolation<PatchOneDto>> violations) {
    return violations.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }

  private void validateAccess(String sub) {
    if (sub == null || sub.isBlank()) {
      throw new IllegalArgumentException("인증 정보가 jwt token 안에 존재하지 않습니다.");
    }
  }
}
