package com.memecommerce.payment.api.handler;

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
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.BaseException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.payment.api.converter.PaymentApiConverter;
import com.memecommerce.payment.api.converter.PaymentView;
import com.memecommerce.payment.api.dto.PaymentRequestDto;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.port.service.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.usecase.result.ConfirmTossPaymentResult;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.platform.adapters.core.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.core.response.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.core.response.ApiSuccessResponses;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.NoSuchElementException;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

/**
 * Routing: POST /v1/orders/{orderId}/payments/confirm
 * Lambda: payment-api-confirm
 *
 * 역할:
 *  - Path의 orderId 추출/검증
 *  - Body DTO 바인딩 + Bean Validation
 *  - (선택) path orderId == body orderId 교차 검증
 *  - Spec 변환 후 도메인 서비스에 위임 (PG 호출은 서비스 내부의 PaymentProvider가 담당)
 */

@Slf4j
public class ConfirmTossPaymentHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  // 도메인 서비스: 내부에서 PaymentProvider(포트) 사용
  private static final PaymentApplicationServiceV1 paymentApplicationService
      = PaymentWiring.paymentApplicationService();

  private static final Validator VALIDATOR
      = Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper OM = JsonMapper.builder()
      .serializationInclusion(JsonInclude.Include.NON_NULL)
      .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
      .build().registerModule(new JavaTimeModule());

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 사용자 검증
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(request);
    if (sub == null || sub.isBlank())
      return ApiErrorResponses.forbidden(
          ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);

    try {
      // 2) Path Param 추출
      String orderId = Optional.ofNullable(event.getPathParameters())
          .map(id -> id.get("orderId"))
          .orElse(null);
      if(orderId == null || orderId.isBlank())
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "route path 안에 orderId가 공란이거나 null입니다.", t0);

      // 3) DTO 검증
      PaymentRequestDto.CreateOneDto dto =
          OM.readValue(request.body(), PaymentRequestDto.CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) Payment 오케스트레이션 레벨에서 결과 반환
      ConfirmTossPaymentResult confirmResult
          = paymentApplicationService.confirm(
              PaymentApiConverter.toConfirmCommand(dto, orderId, PaymentProvider.TOSS.getCode()));

      // 5) 응답 뷰 구성
      PaymentView view = PaymentApiConverter.toView(confirmResult);
      StandardResponse<PaymentView> payload = StandardResponse.ok(view);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException | IllegalStateException bad) {
      log.warn(bad.getMessage());
      return ApiErrorResponses.badRequest("BAD_REQUEST", bad.getMessage(), t0);
    } catch (NoSuchElementException nee) {
      log.warn(nee.getMessage());
      return ApiErrorResponses.notFound("NOT_FOUND", nee.getMessage(), t0);
    } catch (ConditionalCheckFailedException ccfe) {
      log.warn(ccfe.getMessage());
      return ApiErrorResponses.conflict(
          "VERSION_CONFLICT",
          "다른 수정이 먼저 저장되었습니다. 화면을 새로고침 후 다시 시도하세요.", t0);
    } catch (JsonProcessingException jpe) {
      log.warn(jpe.getMessage(), jpe);
      return ApiErrorResponses.serverError(
          "PAYMENT_SERIALIZE_ERROR",
          "결제 처리 중 직렬화에 실패했습니다. 잠시 후 다시 시도해주세요.", t0);
    } catch (UnsupportedOperationException uoe) {
      log.warn(uoe.getMessage());
      return ApiErrorResponses.serverError(
          "NOT-SUPPORTED-PROVIDER-ERROR", uoe.getMessage(), t0);
    } catch (BaseException de) {
      log.warn(de.getMessage());
      String errorCode = de.getErrorCode();
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(errorCode),
          errorCode, de.getMessage(), t0);
    } catch (Exception e) {
      log.error("Unexpected error in ConfirmTossPaymentHandler", e);
      return ApiErrorResponses.serverError(
          "SERVER_ERROR",
          "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해주세요.", t0);
    }
  }
}
