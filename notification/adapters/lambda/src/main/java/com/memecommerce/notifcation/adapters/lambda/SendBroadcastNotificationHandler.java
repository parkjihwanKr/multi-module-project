package com.memecommerce.notifcation.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.notifcation.adapters.lambda.wiring.NotificationWiring;
import com.memecommerce.notifcation.port.app.NotificationApplicationServiceV1;
import com.memecommerce.notifcation.port.usecase.response.SendBroadcastResponse;
import com.memecommerce.notification.api.converter.NotificationApiConverter;
import com.memecommerce.notification.api.dto.NotificationRequestDto;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

// POST /v1/notifications/broadcasts
@Slf4j
public class SendBroadcastNotificationHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final NotificationApplicationServiceV1 notificationApplicationService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public SendBroadcastNotificationHandler(
      NotificationApplicationServiceV1 notificationApplicationService){
    this.notificationApplicationService = notificationApplicationService;
  }

  public SendBroadcastNotificationHandler(){
    this(NotificationWiring.notificationApplicationService());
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

      // 3) Body DTO Validation 검증
      NotificationRequestDto.SendBroadcastDto dto =
          OM.readValue(httpRequest.body(), NotificationRequestDto.SendBroadcastDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) 전체 알림 발송 요청
      SendBroadcastResponse response =
          notificationApplicationService.send(
              NotificationApiConverter.toSendBroadcastRequest(dto, sub));

      // 5) 전체 알림 발송 최종 응답
      StandardResponse<SendBroadcastResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalArgumentException e) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), e.getMessage(), t0);
    } catch (BusinessException e) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(e.getErrorCode()),
          e.getErrorCode(), e.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}

