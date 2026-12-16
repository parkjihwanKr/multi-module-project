package com.memecommerce.emoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.PatchEmojiImageResponse;
import com.memecommerce.emoji.wiring.EmojiWiring;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.emotion.api.dto.EmojiRequestDto;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Locale;
import java.util.Objects;

// Lambda Func name : "patch-emoji-image-adapters"
// Route Path : PATCH /v1/emojis/{id}/images/{emojiImageId}
public class PatchEmojiImageHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final String ILLUSTRATOR = "ILLUSTRATOR";
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();

  private final EmojiApplicationServiceV1 applicationService;

  public PatchEmojiImageHandler() {
    this(EmojiWiring.applicationService());
  }

  public PatchEmojiImageHandler(EmojiApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 1) 인증 토큰에서 사용자 식별자 sub/role를 추출한다.
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);

      String role = AuthClaims.extractRole(httpRequest);
      validateAccess(sub, role, startedAtNanos);

      String emojiId = GatewayRequestParams.requirePathParam(httpRequest, "id");
      String emojiImageId = GatewayRequestParams.requirePathParam(httpRequest, "emojiImageId");

      // 2) 요청 Body를 EmojiPack 생성 DTO로 역직렬화한다.
      EmojiRequestDto.ImageDto dto =
          MAPPER.readValue(httpRequest.body(), EmojiRequestDto.ImageDto.class);

      // 3) EmojiPack 생성 DTO의 요청 값이 유효한지 검증한다.
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);
      }

      // 이미지 변경 요청
      PatchEmojiImageResponse response =
          applicationService.patchImage(
              EmojiApiConverter.toPatchImageFileRequest(emojiId, emojiImageId, sub, role, dto));

      StandardResponse<PatchEmojiImageResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.VALID_ERROR.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private void validateAccess(String sub, String role, long startedAtNanos) {
    if (sub == null || sub.isBlank())
      ApiErrorResponses.forbidden("UNAUTHORIZED", "EmojiPack 생성 권한이 없습니다.", startedAtNanos);

    if (role == null || role.isBlank())
      ApiErrorResponses.forbidden("UNAUTHORIZED", "EmojiPack 생성 권한이 없습니다.", startedAtNanos);

    // 이미지는 illustractor만 가능
    if (ILLUSTRATOR.equals(normalizeRole(role))) throw new IllegalArgumentException();
  }

  private String normalizeRole(String authority) {
    String prefix = "ROLE_";
    String normalizedAuthority = authority.toUpperCase(Locale.ROOT);
    if (!normalizedAuthority.startsWith(prefix)) return normalizedAuthority;
    return normalizedAuthority.substring(prefix.length());
  }
}
