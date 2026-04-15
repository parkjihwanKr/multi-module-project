package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.meme.api.converter.MemeApiConverter;
import com.memecommerce.meme.api.dto.MemeRequestDto;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.usecase.request.PatchMemeRequest;
import com.memecommerce.meme.port.usecase.response.PatchMemeResponse;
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

// Lambda Func name : patch-meme-adapters-${DeployEnv}
// Route Path : PATCH /v1/memes/{id}
// - body : MemeRequestDto.PatchDto
public class PatchMemeHandler implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private final MemeApplicationServiceV1 memeApplicationService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public PatchMemeHandler() {
    this(PlatformWiring.memeApplicationService());
  }

  public PatchMemeHandler(MemeApplicationServiceV1 memeApplicationService){
    this.memeApplicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      // 1) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            ErrorCode.FORBIDDEN.getCode(), "인증 정보가 없습니다.", t0);
      
      // 2) QueryStringParam 안의 id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      
      // 3) Body 파싱 + DTO 검증
      MemeRequestDto.PatchDto dto =
          OM.readValue(httpRequest.body(), MemeRequestDto.PatchDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) Service 요청/응답
      PatchMemeRequest patchMemeRequest = MemeApiConverter.toPatchRequest(id, sub, dto);
      PatchMemeResponse patchMemeResponse = memeApplicationService.patch(patchMemeRequest);

      // 5) Adapters 응답 반환
      StandardResponse<PatchMemeResponse> payload = StandardResponse.ok(patchMemeResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    }catch (Exception e) {
      throw new RuntimeException("에러 : "+ e.getMessage());
    }
  }
}
