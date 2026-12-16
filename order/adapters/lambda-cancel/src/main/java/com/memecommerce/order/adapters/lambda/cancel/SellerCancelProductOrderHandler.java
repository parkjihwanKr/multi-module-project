package com.memecommerce.order.adapters.lambda.cancel;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.contract.app.SellerCancelProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;
import com.memecommerce.order.wiring.cancel.CancelOrderWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// Lambda 함수명: seller-cancel-product-orders-adapters
// 요청 경로: PATCH /v1/seller/orders/{id}/cancel
@Slf4j
public class SellerCancelProductOrderHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private final SellerCancelProductOrderApplicationServiceV1 applicationService;

  public SellerCancelProductOrderHandler(
      SellerCancelProductOrderApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public SellerCancelProductOrderHandler() {
    this(CancelOrderWiring.sellerCancelApplicationService());
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    String sellerSub = null;
    try {
      // 1) 처리 시각 기록

      GatewayHttpRequest request = new ApiGwV2RequestAdapter(event);

      // 2) 사용자 권한 확인
      sellerSub = AuthClaims.extractSub(request);
      if (sellerSub == null || sellerSub.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", startedAtNanos);
      String role = AuthClaims.extractRole(request);
      if (role == null || role.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 jwt token 안에 존재하지 않습니다.", startedAtNanos);

      // 3) 경로에서 주문 ID 추출
      String orderId =
          event.getPathParameters() == null ? null : event.getPathParameters().get("id");
      if (orderId == null || orderId.isBlank())
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "orderId는 필수입니다.", startedAtNanos);

      // 4) 요청 DTO 검증
      OrderRequestDto.SellerCancelProductDto dto =
          MAPPER.readValue(request.body(), OrderRequestDto.SellerCancelProductDto.class);
      var violations = ValidatorHolder.VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      // 5) 주문 취소 요청과 응답 변환
      CancelOrderResponse response =
          applicationService.cancel(
              OrderApiConverter.toSellerCancelProductOrderRequest(dto, orderId, sellerSub, role));
      StandardResponse<CancelOrderResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "요청 본문 JSON을 파싱할 수 없습니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error(
          "SellerCancelProductOrderHandler server error reqId={} sellerSub={}",
          (context == null ? null : context.getAwsRequestId()),
          sellerSub,
          exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private static final class ValidatorHolder {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();
  }
}
