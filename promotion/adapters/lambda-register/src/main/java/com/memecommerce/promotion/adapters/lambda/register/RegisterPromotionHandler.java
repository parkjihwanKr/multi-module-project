package com.memecommerce.promotion.adapters.lambda.register;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RegisterDto;
import com.memecommerce.promotion.contract.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.RegisterPromotionResponse;
import com.memecommerce.promotion.wiring.register.RegisterPromotionWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : register-promotion-adapters
// Route Path : POST /v1/promotions
@Slf4j
public class RegisterPromotionHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final RegisterPromotionApplicationServiceV1 applicationService;
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  public RegisterPromotionHandler(RegisterPromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public RegisterPromotionHandler() {
    this(RegisterPromotionWiring.applicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 조회
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      String role = AuthClaims.extractRole(httpRequest);
      if (role == null || role.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      // 3) DTO Validation
      RegisterDto dto = MAPPER.readValue(httpRequest.body(), RegisterDto.class);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      // 4) 프로모션 초안 등록 요청
      RegisterPromotionResponse response =
          applicationService.register(PromotionApiConverter.toRegisterRequest(sub, role, dto));

      // 5) 최종 응답
      StandardResponse<RegisterPromotionResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "VALIDATION_ERROR", "프로모션 등록 요청 형식이 올바르지 않습니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          "VALIDATION_ERROR", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("프로모션 등록 요청 처리에 실패했습니다.", exception);
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 오류가 발생했습니다.", startedAtNanos);
    }
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}
