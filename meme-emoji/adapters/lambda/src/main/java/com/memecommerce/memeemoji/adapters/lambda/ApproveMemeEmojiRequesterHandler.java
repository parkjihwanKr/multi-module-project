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
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.memeemoji.api.converter.MemeEmojiApiConverter;
import com.memecommerce.memeemoji.api.dto.MemeEmojiRequestDto;
import com.memecommerce.memeemoji.contract.app.ApproveMemeEmojiApplicationServiceV1;
import com.memecommerce.memeemoji.contract.usecase.response.ApproveMemeEmojiFinalResponse;
import com.memecommerce.memeemoji.wiring.MemeEmojiWiring;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;

/*
 * Lambda Func name : approve-meme-emoji-requester-final-adapters
 * Route Path : PATCH /v1/meme-emojis/{id}/approval-requests
 * */
public class ApproveMemeEmojiRequesterHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();
  private static final ProfanityFilter PROFANITY_FILTER = ProfanityFilter.defaultFilter();

  private final ApproveMemeEmojiApplicationServiceV1 memeEmojiApplicationService;

  public ApproveMemeEmojiRequesterHandler() {
    this(MemeEmojiWiring.approveApplicationService());
  }

  public ApproveMemeEmojiRequesterHandler(
      ApproveMemeEmojiApplicationServiceV1 memeApplicationService) {
    this.memeEmojiApplicationService = Objects.requireNonNull(memeApplicationService);
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);

    try {
      // 1) sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);

      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");
      MemeEmojiRequestDto.RequesterFinalReviewDto dto =
          OM.readValue(httpRequest.body(), MemeEmojiRequestDto.RequesterFinalReviewDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }
      if (PROFANITY_FILTER.contains(dto.getName()) || PROFANITY_FILTER.contains(dto.getDescription())) {
        return ApiErrorResponses.badRequest(
            ErrorCode.BAD_REQUEST.getCode(), "name 또는 description에 비속어를 포함할 수 없습니다.", t0);
      }

      ApproveMemeEmojiFinalResponse response
          = memeEmojiApplicationService.approveFinalByRequester(
          MemeEmojiApiConverter.toApproveRequesterFinalRequest(sub, id, dto));
      return ApiSuccessResponses.ok(StandardResponse.ok(response), t0, context.getAwsRequestId());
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
