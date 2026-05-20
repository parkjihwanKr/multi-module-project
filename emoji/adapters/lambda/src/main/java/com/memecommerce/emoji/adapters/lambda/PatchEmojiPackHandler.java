package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiResponse;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.emotion.api.dto.EmojiRequestDto;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;

// Lambda Func name : "patch-emoji-adapters"
// Route Path : PATCH /v1/emojis/{id}
public class PatchEmojiPackHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private final EmojiApplicationServiceV1 emojiApplicationService;

  public PatchEmojiPackHandler() {
    this(PlatformWiring.emojiApplicationService());
  }

  public PatchEmojiPackHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) API Gateway ?”ì²­??ê³µí†µ ?”ì²­ ?´ëŒ‘?°ë¡œ ë³€?˜í•œ??
    var httpRequest = new ApiGwV2RequestAdapter(event);

    // 2) ?‘ë‹µ ì²˜ë¦¬ ?œê°„??ì¸¡ì •?˜ê¸° ?„í•œ ?œì‘ ?œê°„??ê¸°ë¡?œë‹¤.
    long t0 = System.nanoTime();

    try {
      // 3) ?¸ì¦ ? í°?ì„œ ?¬ìš©???ë³„??subë¥?ì¶”ì¶œ?œë‹¤.
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            "UNAUTHORIZED", "Emoji ?˜ì • ê¶Œí•œ???†ìŠµ?ˆë‹¤.", t0);
      }

      // 4) ?”ì²­ Bodyë¥?Emoji ?˜ì • DTOë¡???§?¬í™”?œë‹¤.
      EmojiRequestDto.PatchOneDto dto =
          OM.readValue(httpRequest.body(), EmojiRequestDto.PatchOneDto.class);

      // 5) Emoji ?˜ì • DTO???”ì²­ ê°’ì´ ? íš¨?œì? ê²€ì¦í•œ??
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      // 6) Route Path?ì„œ ?˜ì • ?€??Emoji IDë¥?ì¶”ì¶œ?œë‹¤.
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 7) Emoji ?˜ì • ?”ì²­ ê°ì²´ë¥??ì„±?˜ê³  ApplicationService??ì²˜ë¦¬ë¥??„ì„?œë‹¤.
      PatchEmojiResponse patchEmojiResponse =
          emojiApplicationService.patch(EmojiApiConverter.toPatchRequest(sub, id, dto));

      // 8) Emoji ?˜ì • ê²°ê³¼ë¥??œì? ?‘ë‹µ?¼ë¡œ ê°ì‹¸ ë°˜í™˜?œë‹¤.
      StandardResponse<PatchEmojiResponse> payload = StandardResponse.ok(patchEmojiResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (Exception e) {
      // 9) Emoji ?˜ì • ì²˜ë¦¬ ì¤?ë°œìƒ???ˆì™¸ë¥?BadRequest ?‘ë‹µ?¼ë¡œ ë³€?˜í•œ??
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "Emoji ?˜ì • ì²˜ë¦¬ ì¤??¤ë¥˜ê°€ ë°œìƒ?ˆìŠµ?ˆë‹¤.", t0);
    }
  }
}