package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.RejectDto;
import com.memecommerce.promotion.contract.app.ApprovePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.PatchPromotionResponse;
import com.memecommerce.promotion.wiring.PromotionWiring;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

// Lambda Func name : approve-promotion-draft-adapters
// Route Path : PATCH /v1/promotions/{id}/approve?flags=true|false
@Slf4j
public class ApprovePromotionDraftHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ApprovePromotionApplicationServiceV1 applicationService;
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  public ApprovePromotionDraftHandler() {
    this(PromotionWiring.approveApplicationService());
  }

  public ApprovePromotionDraftHandler(ApprovePromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    String promotionId = null;
    String requestId = context == null ? null : context.getAwsRequestId();

    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 1) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      String role = AuthClaims.extractRole(httpRequest);
      if (!isAdmin(role)) {
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "관리자 권한이 필요합니다.", startedAtNanos);
      }

      promotionId = GatewayRequestParams.requirePathParam(httpRequest, "id");
      boolean approved =
          parseApprovalFlag(GatewayRequestParams.requireQueryParam(httpRequest, "flags"));
      RejectDto dto = parseRejectDto(httpRequest.body(), approved);

      PatchPromotionResponse response =
          applicationService.approve(
              PromotionApiConverter.toApproveRequest(sub, role, promotionId, approved, dto));
      StandardResponse<PatchPromotionResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, startedAtNanos, requestId);
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error(
          "프로모션 초안 승인 처리 실패. requestId={}, promotionId={}, exceptionType={}",
          requestId,
          promotionId,
          exception.getClass().getName(),
          exception);
      String message =
          requestId == null || requestId.isBlank()
              ? "서버 오류가 발생했습니다."
              : "서버 오류가 발생했습니다. 요청 ID: " + requestId;
      return ApiErrorResponses.serverError("SERVER-ERROR", message, startedAtNanos);
    }
  }

  private static boolean isAdmin(String role) {
    return "ADMIN".equalsIgnoreCase(role) || "ROLE_ADMIN".equalsIgnoreCase(role);
  }

  private static boolean parseApprovalFlag(String value) {
    if ("true".equalsIgnoreCase(value)) return true;
    if ("false".equalsIgnoreCase(value)) return false;
    throw new IllegalArgumentException("flags는 true 또는 false여야 합니다.");
  }

  private static RejectDto parseRejectDto(String body, boolean approved) {
    if (approved) return null;
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("거절 사유는 필수입니다.");
    }
    try {
      RejectDto dto = MAPPER.readValue(body, RejectDto.class);
      Set<ConstraintViolation<RejectDto>> violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        throw new IllegalArgumentException(
            violations.stream()
                .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                .collect(Collectors.joining("; ")));
      }
      return dto;
    } catch (JsonProcessingException exception) {
      throw new IllegalArgumentException("요청 본문 형식이 올바르지 않습니다.");
    }
  }
}
