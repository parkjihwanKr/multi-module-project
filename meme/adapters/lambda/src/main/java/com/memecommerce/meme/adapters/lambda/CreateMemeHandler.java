package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.meme.api.converter.MemeApiConverter;
import com.memecommerce.meme.api.dto.MemeRequestDto;
import com.memecommerce.meme.port.app.MemeApplicationServiceV1;
import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import com.memecommerce.meme.port.usecase.response.CreateMemeResponse;
import com.memecommerce.meme.wiring.MemeWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;

// Lambda Func name : create-meme-adapters-${DeployEnv}
// Route Path :  POST /v1/memes
public class CreateMemeHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final MemeApplicationServiceV1 applicationService;
  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public CreateMemeHandler() {
    this(MemeWiring.applicationService());
  }

  public CreateMemeHandler(MemeApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var request = new ApiGwV2RequestAdapter(event);
      String sub = AuthClaims.extractSub(request);

      // 1) Body DTO Validation 검증

      MemeRequestDto.CreateDto dto =
          MAPPER.readValue(request.body(), MemeRequestDto.CreateDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);

      CreateMemeRequest createMemeRequest = MemeApiConverter.toCreateRequest(sub, dto);
      CreateMemeResponse response = applicationService.create(createMemeRequest);

      StandardResponse<CreateMemeResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("BAD-REQUEST", exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }
}
