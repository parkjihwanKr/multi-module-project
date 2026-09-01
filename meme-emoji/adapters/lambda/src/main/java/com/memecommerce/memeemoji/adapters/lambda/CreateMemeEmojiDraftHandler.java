package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.memeemoji.api.converter.MemeEmojiApiConverter;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.contract.app.CreateMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.response.CreateMemeEmojiDraftResponse;
import com.memecommerce.memeemoji.wiring.MemeEmojiWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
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

  private final CreateMemeEmojiApplicationServiceV1 memeEmojiApplicationService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public CreateMemeEmojiDraftHandler() {
    this(MemeEmojiWiring.createDraftApplicationService());
  }

  public CreateMemeEmojiDraftHandler(CreateMemeEmojiApplicationServiceV1 memeApplicationService){
    this.memeEmojiApplicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 시간 조회
    long t0 = System.nanoTime();

    var httpRequest = new ApiGwV2RequestAdapter(event);
    try{
      if ("OPTIONS".equalsIgnoreCase(httpRequest.method())) {
        return ApiSuccessResponses.noContents(t0, context.getAwsRequestId());
      }

      // 2) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);
      String ownerNickname = AuthClaims.extractNickname(httpRequest);
      if (ownerNickname == null || ownerNickname.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            "닉네임 인증 정보가 없습니다.", t0);


      // 3) Body DTO Validation 검증
      MemeEmojiRequestDto.CreateDraftDto dto
          = OM.readValue(httpRequest.body(), MemeEmojiRequestDto.CreateDraftDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) 이모지 초안 생성 요청
      CreateMemeEmojiDraftResponse response
          = memeEmojiApplicationService.createDraft(
              MemeEmojiApiConverter.toCreateDraftRequest(sub, ownerNickname, dto));

      // 5) 이모지 초안 생성 최종 응답
      StandardResponse<CreateMemeEmojiDraftResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalStateException ise) {
      return ApiErrorResponses.serverError(
          ErrorCode.INVALID_JSON.getCode(), ise.getMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}
