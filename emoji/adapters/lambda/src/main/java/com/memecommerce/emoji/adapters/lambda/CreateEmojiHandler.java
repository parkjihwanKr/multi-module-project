package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiResponse;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.emotion.api.dto.EmojiRequestDto;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

// Lambda Func name : "create-emoji-adapters"
// Route Path : POST /v1/emojis
public class CreateEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 emojiApplicationService;
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  public CreateEmojiHandler() {
    this(PlatformWiring.emojiApplicationService());
  }

  public CreateEmojiHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 시간 측정
    var httpRequest = new ApiGwV2RequestAdapter(event);
    long t0 = System.nanoTime();

    try {
      // 2) 사용자 검증
      String sub = AuthClaims.extractSub(httpRequest);
      if(sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("UNAUTHORIZED", "권한이 없습니다.", t0);

      // 3) Body 파싱 + DTO 검증
      EmojiRequestDto.CreateOneDto dto =
          OM.readValue(httpRequest.body(), EmojiRequestDto.CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) 이모지 생성 요청/응답
      CreateEmojiResponse createEmojiResponse
          = emojiApplicationService.create(EmojiApiConverter.toCreateRequest(sub, dto));

      // 5) 최종 응답
      StandardResponse<CreateEmojiResponse> payload = StandardResponse.ok(createEmojiResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.badRequest("BAD-REQUEST", "에러", t0);
    }
  }
}
