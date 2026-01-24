package com.memecommerce.product.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.error.BaseException;
import com.memecommerce.common.web.gateway.GatewayHttpRequest;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.core.response.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.core.response.ApiSuccessResponses;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.product.api.converter.ProductApiConverter;
import com.memecommerce.product.api.dto.ProductRequestDto;
import com.memecommerce.product.api.view.ProductView;
import com.memecommerce.product.port.service.ProductApplicationServiceV1;
import com.memecommerce.product.port.usecase.result.CreateProductResult;
import com.memecommerce.product.wiring.ProductWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CreateProductHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final ProductApplicationServiceV1 productApplicationService
      = ProductWiring.productApplicationService();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  @Override
  public APIGatewayV2HTTPResponse handleRequest(
      APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

    try {
      // 1) sub 검증
      String sub = AuthClaims.extractSub(req);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);

      // 2) 파싱 + Bean Validation (형식/범위)
      ProductRequestDto.CreateDto dto
          = OM.readValue(req.body(), ProductRequestDto.CreateDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);
      }

      // 3) 상품 생성
      CreateProductResult productResult
          = productApplicationService.create(ProductApiConverter.toCreateCommand(dto, sub));

      // 4) 응답
      StandardResponse<ProductView> payload
          = StandardResponse.ok(ProductApiConverter.toView(productResult));

      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (JsonProcessingException jpe) {
      return ApiErrorResponses.badRequest("INVALID_JSON", "요청 본문 JSON 파싱 오류", t0);
    } catch (BaseException be){ //| FileCustomException de) {
      String errorCode = be.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode, be.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER_ERROR", e.getMessage(), t0);
    }
  }

  private static String joinMessages(Set<ConstraintViolation<ProductRequestDto.CreateDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
