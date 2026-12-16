package com.memecommerce.chatbot.adapters.lambda;

import com.amazonaws.services.lambda.runtime.*;
import com.amazonaws.services.lambda.runtime.events.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.chatbot.api.*;
import com.memecommerce.chatbot.contract.*;
import com.memecommerce.chatbot.wiring.ChatbotWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.response.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;

// Route Path: POST /v1/chatbots/support/messages
// Lambda Func name : message-chatbot-adapters-{DeployEnv}
public final class CreateChatbotMessageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private final CreateChatbotMessageApplicationServiceV1 applicationService;

  public CreateChatbotMessageHandler() {
    this(ChatbotWiring.application());
  }

  public CreateChatbotMessageHandler(CreateChatbotMessageApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      // 1) 아이디 추출
      String id =
          event == null || event.getPathParameters() == null
              ? "support"
              : event.getPathParameters().getOrDefault("id", "support");

      // 2) JSON 파싱 전 원본 본문 크기를 제한한다. 질문 길이는 요청 객체에서 검증한다.
      String body = event.getBody();
      if (body == null || body.length() > ChatbotErrors.maximumBodyLength())
        throw ChatbotErrors.invalidBody();

      // 3) Base64 본문을 디코딩한다.
      if (Boolean.TRUE.equals(event.getIsBase64Encoded()))
        body = new String(Base64.getDecoder().decode(body), StandardCharsets.UTF_8);

      // 4) JSON을 원시 입력 DTO로 변환한다.
      ChatbotRequestDto dto = MAPPER.readValue(body, ChatbotRequestDto.class);
      if (dto == null) throw ChatbotErrors.invalidBody();

      // 5) 챗봇 ID·질문·검색 조건 검증과 고객센터 모드 결정은 요청 객체가 담당한다.
      CreateChatbotMessageRequest request = ChatbotApiConverter.toCreateRequest(id, dto);
      CreateChatbotMessageResponse response = applicationService.create(request);
      return ApiSuccessResponses.ok(
          StandardResponse.ok(response),
          startedAtNanos,
          context == null ? null : context.getAwsRequestId());
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.from(ChatbotErrors.invalidJson(), startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.from(ChatbotErrors.invalidBody(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      if (context != null)
        context.getLogger().log("챗봇 요청 실패: " + exception.getClass().getSimpleName());
      return ApiErrorResponses.from(ChatbotErrors.unavailable(), startedAtNanos);
    }
  }
}
