package com.memecommerce.post.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.web.response.StandardResponse;
import com.memecommerce.common.web.utils.AuthClaims;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.post.api.converter.PostApiConverter;
import com.memecommerce.post.api.dto.PostRequestDto;
import com.memecommerce.post.port.app.PostApplicationServiceV1;
import com.memecommerce.post.port.usecase.response.CreatePostResponse;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

public class CreatePostHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final PostApplicationServiceV1 postApplicationService;
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator();

  public CreatePostHandler(){
    this(PlatformWiring.postApplicationService());
  }

  public CreatePostHandler(PostApplicationServiceV1 postApplicationService){
    this.postApplicationService = postApplicationService;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context){
    long t0 = System.nanoTime();
    var httpRequest = new ApiGwV2RequestAdapter(event);
    try {
      String sub = AuthClaims.extractSub(httpRequest);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            "UNAUTHORIZED", "게시글 생성 권한이 없습니다.", t0);
      }

      // 4) 요청 Body를 Emoji 생성 DTO로 역직렬화한다.
      PostRequestDto.CreateOneDto dto =
          OM.readValue(httpRequest.body(), PostRequestDto.CreateOneDto.class);

      // 5) Emoji 생성 DTO의 요청 값이 유효한지 검증한다.
      var violations = VALIDATOR.validate(dto);
      if (!violations.isEmpty()) {
        return ApiErrorResponses.badRequest(
            ErrorCode.VALID_ERROR.getCode(), ValidationMessages.joinMessages(violations), t0);
      }

      CreatePostResponse response = postApplicationService.create(
          PostApiConverter.toCreateRequest(sub, dto));

      StandardResponse<CreatePostResponse> payload = StandardResponse.ok(response);
      return ApiSuccessResponses.ok(
          payload, t0, event.getRequestContext().getRequestId());
    }catch (Exception e) {
      return ApiErrorResponses.serverError(
          ErrorCode.SERVER_ERROR.getCode(), "에러", t0);
    }
  }
}
