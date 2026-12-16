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
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.contract.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.contract.usecase.response.CreateProductDraftResponse;
import com.memecommerce.product.wiring.crud.ProductCrudWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Lambda 함수명: "create-product-draft-adapters"
// 요청 경로: POST /v1/products/drafts
@Slf4j
public class CreateProductDraftHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  private final CreateProductApplicationServiceV1 applicationService;

  public CreateProductDraftHandler() {
    this(ProductCrudWiring.createApplication());
  }

  public CreateProductDraftHandler(CreateProductApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long startedAtNanos = System.nanoTime();
    try {
      // 2) API Gateway 요청을 공통 요청 어댑터로 변환한다.
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      // 3) 인증 토큰에서 사용자 식별자 sub를 추출한다.
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", startedAtNanos);
      }

      // 4) 요청 Body를 상품 초안 생성 DTO로 역직렬화한다.
      ProductRequestDto.CreateDraftDto dto =
          MAPPER.readValue(req.body(), ProductRequestDto.CreateDraftDto.class);

      // 5) 상품 초안 생성 DTO의 Bean Validation을 수행한다.
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), startedAtNanos);
      }

      // 6) 상품 초안 생성 요청 객체를 생성하고 ApplicationService에 위임한다.
      CreateProductDraftResponse response =
          applicationService.createDraft(ProductApiConverter.toCreateRequest(dto, sub));

      // 7) 상품 초안 생성 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<CreateProductDraftResponse> payload = StandardResponse.ok(response);

      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));

    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static String joinMessages(
      Set<ConstraintViolation<ProductRequestDto.CreateDraftDto>> violations) {
    return violations.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
