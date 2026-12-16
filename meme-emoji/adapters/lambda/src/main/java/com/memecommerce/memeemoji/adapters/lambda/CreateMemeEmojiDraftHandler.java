package com.memecommerce.memeemoji.adapters.lambda;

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
import com.memecommerce.memeemoji.api.converter.MemeEmojiApiConverter;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.contract.app.CreateMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.wiring.MemeEmojiWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : create-meme-emoji-draft-adapters
 * Route Path : POST /v1/meme-emojis/drafts
 * */
@Slf4j
public class CreateMemeEmojiDraftHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final CreateMemeEmojiApplicationServiceV1 applicationService;
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public CreateMemeEmojiDraftHandler() {
    this(MemeEmojiWiring.createDraftApplicationService());
  }

  public CreateMemeEmojiDraftHandler(CreateMemeEmojiApplicationServiceV1 memeApplicationService) {
    this.applicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 시간 조회
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      if ("OPTIONS".equalsIgnoreCase(httpRequest.method())) {
        return ApiSuccessResponses.noContents(
            startedAtNanos, (context == null ? null : context.getAwsRequestId()));
      }

      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      String ownerNickname = AuthClaims.extractNickname(httpRequest);
      if (ownerNickname == null || ownerNickname.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            "닉네임 인증 정보가 없습니다.",
            startedAtNanos);

      // 3) Body DTO Validation 검증
      MemeEmojiRequestDto.CreateDraftDto dto =
          MAPPER.readValue(httpRequest.body(), MemeEmojiRequestDto.CreateDraftDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);

      // 4) 이모지 초안 생성 요청
      CreateMemeEmojiDraftResponse response =
          applicationService.createDraft(
              MemeEmojiApiConverter.toCreateDraftRequest(sub, ownerNickname, dto));

      // 5) 이모지 초안 생성 최종 응답
      StandardResponse<CreateMemeEmojiDraftResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}
