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
import com.memecommerce.memeemoji.contract.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.response.SubmitMemeEmojiFinalsResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda Func name : submit-meme-emoji-final-adapters
 * Route Path : PATCH /v1/meme-emojis/{id}/finals
 * */
@Slf4j
public class SubmitMemeEmojiFinalHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeEmojiApplicationServiceV1 memeEmojiApplicationService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public SubmitMemeEmojiFinalHandler() {
    this(PlatformWiring.memeEmojiApplicationService());
  }

  public SubmitMemeEmojiFinalHandler(MemeEmojiApplicationServiceV1 memeApplicationService) {
    this.memeEmojiApplicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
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

      // 3) Create RequestDto 검증
      MemeEmojiRequestDto.CreateOneDto dto =
          OM.readValue(httpRequest.body(), MemeEmojiRequestDto.CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      // 4) Route path id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 5) 밈모지 최종안 제출 요청
      SubmitMemeEmojiFinalsResponse response =
          memeEmojiApplicationService.submitFinals(
              MemeEmojiApiConverter.toCreateRequest(sub, id, dto));

      // 6) 밈모지 최종안 제출 최종 응답
      StandardResponse<SubmitMemeEmojiFinalsResponse> payload = StandardResponse.ok(response);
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

