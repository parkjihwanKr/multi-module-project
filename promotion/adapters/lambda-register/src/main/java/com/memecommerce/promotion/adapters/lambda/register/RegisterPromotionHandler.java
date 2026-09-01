package com.memecommerce.promotion.adapters.lambda.register;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.api.dto.PromotionRequestDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RegisterDto;
import com.memecommerce.promotion.contract.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.RegisterPromotionResponse;
import com.memecommerce.promotion.wiring.register.RegisterPromotionWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : register-promotion-adapters
// Route Path : POST /v1/promotions
@Slf4j
public class RegisterPromotionHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final RegisterPromotionApplicationServiceV1 applicationService;
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  public RegisterPromotionHandler(
      RegisterPromotionApplicationServiceV1 applicationService){
    this.applicationService = applicationService;
  }

  public RegisterPromotionHandler(){
    this(RegisterPromotionWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 시간 조회
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 3) DTO Validation
      PromotionRequestDto.RegisterDto dto
          = OM.readValue(httpRequest.body(), PromotionRequestDto.RegisterDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", joinMessages(violations), t0);
      }

      // 4) 프로모션 초안 등록 요청
      RegisterPromotionResponse response
        = applicationService.register(
            PromotionApiConverter.toRegisterRequest(sub, dto));

      // 5) 최종 응답
      StandardResponse<RegisterPromotionResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(),
          de.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError("SERVER-ERROR", "?�러", t0);
    }
  }

  private static String joinMessages(Set<ConstraintViolation<RegisterDto>> v) {
    return v.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
