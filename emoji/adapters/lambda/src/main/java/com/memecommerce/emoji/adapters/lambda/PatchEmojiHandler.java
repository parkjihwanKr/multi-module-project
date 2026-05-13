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
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.emotion.api.dto.EmojiRequestDto;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

// Lambda Func name : "patch-emoji-adapters"
// Route Path : PATCH /v1/emojis/{id}
public class PatchEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final EmojiApplicationServiceV1 emojiApplicationService;
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  public PatchEmojiHandler() {
    this(PlatformWiring.emojiApplicationService());
  }

  public PatchEmojiHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) ?占쎄컙 痢≪젙
    var httpRequest = new ApiGwV2RequestAdapter(event);
    long t0 = System.nanoTime();

    try {
      // 2) ?占쎌슜??寃占?
      String sub = AuthClaims.extractSub(httpRequest);
      if(sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden("UNAUTHORIZED", "沅뚰븳???占쎌뒿?占쎈떎.", t0);

      // 3) Body ?占쎌떛 + DTO 寃占?
      EmojiRequestDto.PatchOneDto dto =
          OM.readValue(httpRequest.body(), EmojiRequestDto.PatchOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) Route Path emojiId 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 5) ?占쎈え吏 ?占쎌꽦 ?占쎌껌/?占쎈떟
      PatchEmojiResponse patchEmojiResponse
          = emojiApplicationService.patch(EmojiApiConverter.toPatchRequest(sub, id, dto));

      // 6) 理쒖쥌 ?占쎈떟
      StandardResponse<PatchEmojiResponse> payload = StandardResponse.ok(patchEmojiResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.badRequest("BAD-REQUEST", "?占쎈윭", t0);
    }
  }
}

