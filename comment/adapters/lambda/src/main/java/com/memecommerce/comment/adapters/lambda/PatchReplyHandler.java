package com.memecommerce.comment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.comment.api.converter.CommentApiConverter;
import com.memecommerce.comment.api.dto.ReplyRequestDto;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.port.usecase.response.PatchReplyResponse;
import com.memecommerce.comment.wiring.CommentWiring;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Objects;

/*
 * Route Path : PATCH /v1/comments/{commentId}/replies/{id}
 * Lambda Func name : patch-reply-adapters
 * */
public class PatchReplyHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
  private final ReplyApplicationServiceV1 applicationService;

  public PatchReplyHandler() {
    this(CommentWiring.replyApplicationService());
  }

  public PatchReplyHandler(ReplyApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();
    try {
      var httpRequest = new ApiGwV2RequestAdapter(event);

      // 1) jwt token 안에서 sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      String role = AuthClaims.extractRole(httpRequest);

      // 2) QueryStringParam id 추출
      String commentId = GatewayRequestParams.requirePathParam(httpRequest, "commentId");
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 3) Body DTO Validation 검증
      ReplyRequestDto.PatchOneDto dto =
          MAPPER.readValue(httpRequest.body(), ReplyRequestDto.PatchOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(),
            ValidationMessages.joinMessages(violations),
            startedAtNanos);

      // 4) 댓글 요청
      PatchReplyResponse response =
          applicationService.patch(
              CommentApiConverter.toPatchReplyRequest(id, commentId, sub, role, dto.getContent()));

      // 5) 최종 응답
      StandardResponse<PatchReplyResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(
          "INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다.", startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "SERVER-ERROR", startedAtNanos);
    }
  }
}
