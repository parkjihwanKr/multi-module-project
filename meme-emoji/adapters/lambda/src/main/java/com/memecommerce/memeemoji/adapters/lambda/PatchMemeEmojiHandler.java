package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.memeemoji.api.converter.MemeEmojiApiConverter;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.usecase.response.PatchMemeEmojiResponse;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.request.GatewayRequestParams;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PatchMemeEmojiHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final MemeEmojiApplicationServiceV1 memeEmojiApplicationService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public PatchMemeEmojiHandler() {
    this(PlatformWiring.memeEmojiApplicationService());
  }

  public PatchMemeEmojiHandler(MemeEmojiApplicationServiceV1 memeApplicationService) {
    this.memeEmojiApplicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) 응답 시간 측정
    long t0 = System.nanoTime();

    // 2) 인증 주체(sub)와 공통 HTTP 어댑터 준비
    var httpRequest = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(httpRequest);

    try {
      // 3) PATCH body 파싱 및 DTO 유효성 검증
      MemeEmojiRequestDto.PatchOneDto dto =
          OM.readValue(httpRequest.body(), MemeEmojiRequestDto.PatchOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      // 4) 수정 대상 meme-emoji id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 5) API DTO -> usecase request 변환 후 patch 처리
      PatchMemeEmojiResponse response =
          memeEmojiApplicationService.patch(MemeEmojiApiConverter.toPatchRequest(sub, id, dto));

      // 6) 표준 성공 응답 반환
      StandardResponse<PatchMemeEmojiResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (IllegalStateException ise) {
      return ApiErrorResponses.serverError(
          ErrorCode.INVALID_JSON.getCode(), ise.getMessage(), t0);
    } catch (IllegalArgumentException iae) {
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), iae.getMessage(), t0);
    } catch (DomainException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), e.getMessage(), t0);
    }
  }
}
