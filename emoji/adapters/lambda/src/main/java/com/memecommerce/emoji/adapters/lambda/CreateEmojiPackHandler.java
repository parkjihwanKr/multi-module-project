package com.memecommerce.emoji.adapters.lambda;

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
import com.memecommerce.emoji.port.app.EmojiApplicationServiceV1;
import com.memecommerce.emoji.port.usecase.response.CreateEmojiPackResponse;
import com.memecommerce.emoji.wiring.EmojiWiring;
import com.memecommerce.emotion.api.converter.EmojiApiConverter;
import com.memecommerce.emotion.api.dto.EmojiRequestDto;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Objects;

// Lambda Func name : "create-emoji-pack-adapters"
// Route Path : POST /v1/emojis
public class CreateEmojiPackHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();

  private final EmojiApplicationServiceV1 emojiApplicationService;

  public CreateEmojiPackHandler() {
    this(EmojiWiring.applicationService());
  }

  public CreateEmojiPackHandler(EmojiApplicationServiceV1 emojiApplicationService) {
    this.emojiApplicationService = Objects.requireNonNull(emojiApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    // 1) API Gateway 요청을 공통 요청 어댑터로 변환한다.
    var httpRequest = new ApiGwV2RequestAdapter(event);

    // 2) 응답 처리 시간을 측정하기 위한 시작 시간을 기록한다.
    long t0 = System.nanoTime();

    try {
      // 3) 인증 토큰에서 사용자 식별자 sub를 추출한다.
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 4) 요청 Body를 EmojiPack 생성 DTO로 역직렬화한다.
      EmojiRequestDto.CreateOneDto dto =
          OM.readValue(httpRequest.body(), EmojiRequestDto.CreateOneDto.class);

      // 5) EmojiPack 생성 DTO의 요청 값이 유효한지 검증한다.
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      // 6) EmojiPack 생성 요청 객체를 생성하고 ApplicationService에 처리를 위임한다.
      CreateEmojiPackResponse createEmojiResponse =
          emojiApplicationService.create(EmojiApiConverter.toCreateRequest(sub, dto));

      // 7) EmojiPack 생성 결과를 표준 응답으로 감싸 반환한다.
      StandardResponse<CreateEmojiPackResponse> payload = StandardResponse.ok(createEmojiResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (Exception e) {
      context.getLogger().log("CreateEmojiPackHandler unexpected failure\n" + stackTrace(e));
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), "EmojiPack 생성 처리 중 오류가 발생했습니다.", t0);
    }
  }

  private static String stackTrace(Exception exception) {
    StringWriter writer = new StringWriter();
    exception.printStackTrace(new PrintWriter(writer));
    return writer.toString();
  }
}
