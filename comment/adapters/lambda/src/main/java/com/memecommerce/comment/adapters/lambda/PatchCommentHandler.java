package com.memecommerce.comment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.comment.api.converter.CommentApiConverter;
import com.memecommerce.comment.api.dto.CommentRequestDto;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.usecase.response.CreateCommentResponse;
import com.memecommerce.comment.port.usecase.response.PatchCommentResponse;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/*
 * Route Path : POST /v1/comments/{id}
 * Lambda Func name : patch-comment-adapters
 * */
public class PatchCommentHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private final CommentApplicationServiceV1 commentApplicationService;

  public PatchCommentHandler(){
    this(PlatformWiring.commentApplicationService());
  }

  public PatchCommentHandler(CommentApplicationServiceV1 commentApplicationService){
    this.commentApplicationService = commentApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      // 1) jwt token 안에서 sub 추출
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), t0);
      String role = AuthClaims.extractRole(httpRequest);

      // 2) QueryStringParam id 추출
      String id = GatewayRequestParams.requirePathParam(httpRequest, "id");

      // 3) Body DTO Validation 검증
      CommentRequestDto.PatchOneDto dto =
          OM.readValue(httpRequest.body(), CommentRequestDto.PatchOneDto.class);
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty())
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);

      // 4) 댓글 요청
      PatchCommentResponse response
          = commentApplicationService.patch(
              CommentApiConverter.toPatchRequest(id, sub, role, dto.getContent()));

      // 5) 최종 응답
      StandardResponse<PatchCommentResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(payload, t0, context.getAwsRequestId());
    } catch (BusinessException be) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(be.getErrorCode()),
          be.getErrorCode(),
          be.getMessage(),
          t0);
    } catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "SERVER-ERROR", t0);
    }
  }
}
