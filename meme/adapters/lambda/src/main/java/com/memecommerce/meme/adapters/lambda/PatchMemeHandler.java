package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.paltform.lambda.http.auth.AuthClaims;
import com.memecommerce.meme.api.converter.MemeApiConverter;
import com.memecommerce.meme.api.dto.MemeRequestDto;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.usecase.request.PatchMemeRequest;
import com.memecommerce.meme.port.usecase.response.PatchMemeResponse;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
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
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      // 2) QueryStringParam id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      
      // 3) Body DTO Validation 검증
      MemeRequestDto.PatchDto dto =
          OM.readValue(httpRequest.body(), MemeRequestDto.PatchDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) Service ?占쎌껌/?占쎈떟
      PatchMemeRequest patchMemeRequest = MemeApiConverter.toPatchRequest(id, sub, dto);
      PatchMemeResponse patchMemeResponse = memeApplicationService.patch(patchMemeRequest);

      // 5) Adapters ?占쎈떟 諛섑솚
      StandardResponse<PatchMemeResponse> payload = StandardResponse.ok(patchMemeResponse);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException de) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(de.getErrorCode()),
          de.getErrorCode(), de.getMessage(), t0);
    } catch (Exception e) {
      throw new RuntimeException("?占쎈윭 : "+ e.getMessage());
    }
  }
}

