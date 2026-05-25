package com.memecommerce.memeemoji.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.memeemoji.api.converter.MemeEmojiApiConverter;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.port.app.MemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.port.usecase.response.SubmitMemeEmojiFinalsResponse;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.Objects;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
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
    // 1) ?占쎈떟 ?占쎄컙 痢≪젙
    long t0 = System.nanoTime();

    // 2) ?占쎌쬆 sub 異붿텧
    var httpRequest = new ApiGwV2RequestAdapter(event);
    String sub = AuthClaims.extractSub(httpRequest);
    try {
      // 3) ?占쎌껌 body ?占쎌떛 占?DTO 寃占?
      MemeEmojiRequestDto.CreateOneDto dto =
          OM.readValue(httpRequest.body(), MemeEmojiRequestDto.CreateOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      // 4) ?占쎌꽦 ?占??memeEmoji id 異붿텧
      String id = GatewayRequestParams.requireQueryParam(httpRequest, "id");

      // 5) API DTO占?usecase request占?蹂?????占쎌꽦 ?占쎌껌
      SubmitMemeEmojiFinalsResponse response =
          memeEmojiApplicationService.submitFinals(MemeEmojiApiConverter.toCreateRequest(sub, id, dto));

      // 6) ?占쏙옙? ?占쎄났 ?占쎈떟 諛섑솚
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

