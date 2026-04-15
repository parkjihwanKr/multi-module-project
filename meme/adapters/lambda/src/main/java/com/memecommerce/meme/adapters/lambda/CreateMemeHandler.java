package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.meme.api.converter.MemeApiConverter;
import com.memecommerce.meme.api.dto.MemeRequestDto;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import com.memecommerce.meme.port.usecase.response.CreateMemeResponse;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.response.ErrorCode;
import com.memecommerce.platform.adapters.lambda.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.adapters.lambda.response.ApiErrorResponses;
import com.memecommerce.platform.adapters.lambda.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

// Lambda Func name : create-meme-adapters-${DeployEnv}
// Route Path :  POST /v1/memes/{id}
public class CreateMemeHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeApplicationServiceV1 memeApplicationService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public CreateMemeHandler() {
    this(PlatformWiring.memeApplicationService());
  }

  public CreateMemeHandler(MemeApplicationServiceV1 memeApplicationService){
    this.memeApplicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    // 1) 로그 기록용
    long t0 = System.nanoTime();
    var request = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(request);

    // 2) Body 파싱 + DTO 검증
    // - Meme 다중 업로드 최대 열 개 수용
    try {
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
      CreateMemeResponse response = memeApplicationService.create(createMemeRequest);

      // 4) 응답 반환
      StandardResponse<CreateMemeResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.badRequest(ErrorCode.BAD_REQUEST.getCode(), "error", t0);
    }
  }
}
