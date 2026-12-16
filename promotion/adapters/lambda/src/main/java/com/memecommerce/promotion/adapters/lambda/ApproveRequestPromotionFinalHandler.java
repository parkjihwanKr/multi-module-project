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
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.api.dto.PromotionRequestDto.ApproveFinalDto;
import com.memecommerce.promotion.contract.app.ApprovePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.ApproveRequesterPromotionFinalResponse;
import com.memecommerce.promotion.wiring.PromotionWiring;
import java.util.Objects;

// Lambda Func name : approve-requester-promotion-final--adapters
// Route Path : PATCH /v1/promotions/{id}/approve
public class ApproveRequestPromotionFinalHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final ApprovePromotionApplicationServiceV1 applicationService;
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  public ApproveRequestPromotionFinalHandler(
      ApprovePromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public ApproveRequestPromotionFinalHandler() {
    this(PromotionWiring.approveApplicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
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
      // 2) 프로모션 ID 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      boolean flags =
          parseApprovalFlag(GatewayRequestParams.requireQueryParam(httpRequest, "flags"));
      ApproveFinalDto dto = parseApproveFinalDto(httpRequest.body(), flags);

      ApproveRequesterPromotionFinalResponse response =
          applicationService.approveRequesterFinal(
              PromotionApiConverter.toApproveRequesterFinalRequest(sub, role, id, flags, dto));

      StandardResponse<ApproveRequesterPromotionFinalResponse> payload =
          StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, event.getRequestContext().getRequestId());

    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD_REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static boolean parseApprovalFlag(String value) {
    if ("true".equalsIgnoreCase(value)) return true;
    if ("false".equalsIgnoreCase(value)) return false;
    throw new IllegalArgumentException("flags는 true 또는 false여야 합니다.");
  }

  private static ApproveFinalDto parseApproveFinalDto(String body, boolean approved) {
    if (body == null || body.isBlank()) {
      if (approved) return null;
      throw new IllegalArgumentException("거절 사유는 필수입니다.");
    }
    try {
      ApproveFinalDto dto = MAPPER.readValue(body, ApproveFinalDto.class);
      if (!approved && dto.getRejectReason() == null) {
        throw new IllegalArgumentException("거절 사유는 필수입니다.");
      }
      return dto;
    } catch (JsonProcessingException exception) {
      throw new IllegalArgumentException("요청 본문 형식이 올바르지 않습니다.");
    }
  }
}
