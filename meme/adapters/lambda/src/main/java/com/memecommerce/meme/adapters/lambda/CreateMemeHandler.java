package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.meme.api.converter.MemeApiConverter;
import com.memecommerce.meme.api.dto.MemeRequestDto;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.service.MemeCommandServiceV1;
import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import com.memecommerce.meme.port.usecase.response.CreateMemeResponse;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

public class CreateMemeHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeCommandServiceV1 memeCommandService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public CreateMemeHandler(MemeCommandServiceV1 memeCommandService){
    this.memeCommandService = memeCommandService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 로그 기록용
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(request);

    // 2) Body 파싱 + DTO 검증
    // - Meme 다중 업로드 최대 열 개 수용
    MemeRequestDto.CreateDto dto = null;
    try {
      dto = OM.readValue(request.body(), MemeRequestDto.CreateDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
    }catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }

    // 3) AppService Req, Resp 전달
    CreateMemeRequest createMemeRequest = MemeApiConverter.toCreateRequest(sub, dto);
    CreateMemeResponse response = memeCommandService.create(createMemeRequest);

    // 4) 응답 반환
    return null;
  }
}
