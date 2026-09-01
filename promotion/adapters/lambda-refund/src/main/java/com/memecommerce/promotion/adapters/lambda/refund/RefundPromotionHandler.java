package com.memecommerce.promotion.adapters.lambda.refund;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.idempotency.IdempotencyKeyValidator;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.contract.request.HttpHeaders;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.api.dto.PromotionRequestDto;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RefundDto;
import com.memecommerce.promotion.contract.app.RefundPromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.RefundPromotionResponse;
import com.memecommerce.promotion.wiring.refund.RefundPromotionWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : refund-promotion-adapters
// Route Path : PATCH /v1/promotions/{id}/refund
@Slf4j
public class RefundPromotionHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private final RefundPromotionApplicationServiceV1 applicationService;

  public RefundPromotionHandler() {
    this(RefundPromotionWiring.applicationService());
  }

  public RefundPromotionHandler(RefundPromotionApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      if (httpRequest.body() == null || httpRequest.body().isBlank()) {
        return ApiErrorResponses.badRequest("VALIDATION_ERROR", "요청 본문은 필수입니다.", t0);
      }

      PromotionRequestDto.RefundDto dto =
          OM.readValue(httpRequest.body(), PromotionRequestDto.RefundDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), joinMessages(violations), t0);
      }

      String rawIdemKey =
          HttpHeaders.readIgnoreCase(event.getHeaders(), IdempotencyKeyValidator.HEADER);
      String uuidIdemKey = IdempotencyKeyValidator.requireValidRaw(rawIdemKey);

      RefundPromotionResponse response =
          applicationService.refund(
              PromotionApiConverter.toRefundRequest(sub, id, uuidIdemKey, dto));
      StandardResponse<RefundPromotionResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (BusinessException e) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(e.getErrorCode()),
          e.getErrorCode(),
          e.getMessage(),
          t0);
    } catch (Exception e) {
      log.error("Refund promotion failed.", e);
      return ApiErrorResponses.serverError("SERVER-ERROR", "서버 오류", t0);
    }
  }

  private static String joinMessages(Set<ConstraintViolation<RefundDto>> violations) {
    return violations.stream()
        .map(cv -> cv.getPropertyPath() + " " + cv.getMessage())
        .collect(Collectors.joining("; "));
  }
}
