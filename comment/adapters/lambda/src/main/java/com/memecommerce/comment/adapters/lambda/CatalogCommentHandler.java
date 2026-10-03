package com.memecommerce.comment.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.memecommerce.comment.api.converter.CatalogCommentApiConverter;
import com.memecommerce.comment.api.dto.CatalogCommentRequestDto;
import com.memecommerce.comment.port.service.CatalogCommentServiceV1;
import com.memecommerce.comment.port.usecase.request.*;
import com.memecommerce.comment.port.usecase.response.CatalogCommentResponse;
import com.memecommerce.comment.wiring.CommentWiring;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.mapper.DomainErrorHttpMapper;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.api.utils.ValidationMessages;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.common.pagination.PageQueryParamNames;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.request.GatewayRequestParams;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Map;

public final class CatalogCommentHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {
  private static final ObjectMapper JSON = JsonMapperFactory.defaultMapper();
  private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();
  private final CatalogCommentServiceV1 service;

  public CatalogCommentHandler() { this(CommentWiring.catalogCommentService()); }

  public CatalogCommentHandler(CatalogCommentServiceV1 service) {
    this.service = service;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long started = System.nanoTime();
    ApiGwV2RequestAdapter request = new ApiGwV2RequestAdapter(event);

    try {
      String route = event.getRouteKey();
      if ("GET /v1/catalog-comment-policy".equals(route)
          || ("$default".equals(route) && "GET".equals(request.method())
              && ("/v1/catalog-comment-policy".equals(event.getRawPath())
                  || "/".equals(event.getRawPath()))))
        return ok(CatalogCommentPolicyResponse.current(), started, context);
      if ("GET /v1/commerce-catalogs/{id}/comments".equals(route)
          || "GET /{id}/comments".equals(route))
        return ok(service.getPage(new GetCatalogCommentPageRequest(
            GatewayRequestParams.requirePathParam(request, "id"), pageRequest(request))), started, context);
      if ("GET /v1/catalog-comments/{commentId}/replies".equals(route)
          || "GET /{commentId}/replies".equals(route))
        return ok(service.getReplies(new GetCatalogReplyPageRequest(
            GatewayRequestParams.requirePathParam(request, "commentId"), pageRequest(request))), started, context);

      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank())
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(), started);

      if ("GET /v1/catalog-comments/me".equals(route) || "GET /me".equals(route))
        return ok(Map.of("authorKey", CatalogCommentResponse.authorKey(sub)), started, context);

      Object result = switch (route) {
        case "POST /v1/commerce-catalogs/{id}/comments", "POST /{id}/comments" -> {
          CatalogCommentRequestDto.CreateDto dto = JSON.readValue(request.body(),
              CatalogCommentRequestDto.CreateDto.class);
          validate(dto);
          yield service.create(CatalogCommentApiConverter.toCreateRequest(sub,
              GatewayRequestParams.requirePathParam(request, "id"), dto));
        }
        case "POST /v1/catalog-comments/{commentId}/replies", "POST /{commentId}/replies" -> {
          CatalogCommentRequestDto.ReplyDto dto = JSON.readValue(request.body(),
              CatalogCommentRequestDto.ReplyDto.class);
          validate(dto);
          yield service.reply(CatalogCommentApiConverter.toReplyRequest(sub,
              GatewayRequestParams.requirePathParam(request, "commentId"), dto));
        }
        case "PATCH /v1/catalog-comments/{id}", "PATCH /{id}" -> {
          CatalogCommentRequestDto.PatchDto dto = JSON.readValue(request.body(),
              CatalogCommentRequestDto.PatchDto.class);
          validate(dto);
          yield service.patch(CatalogCommentApiConverter.toPatchRequest(sub,
              GatewayRequestParams.requirePathParam(request, "id"), dto));
        }
        case "DELETE /v1/catalog-comments/{id}", "DELETE /{id}" -> {
          service.deleteByAuthor(DeleteCatalogCommentRequest.of(sub,
              GatewayRequestParams.requirePathParam(request, "id")));
          yield "삭제되었습니다.";
        }
        case "PATCH /v1/catalog-comments/{id}/hide", "PATCH /{id}/hide" -> {
          service.hideForProfanity(new HideCatalogCommentRequest(sub,
              AuthClaims.extractRole(request), GatewayRequestParams.requirePathParam(request, "id")));
          yield "욕설·금지어 기준에 따라 숨김 처리되었습니다.";
        }
        case "PATCH /v1/catalog-comments/{id}/restore", "PATCH /{id}/restore" -> {
          service.restoreAfterAppeal(new RestoreCatalogCommentRequest(sub,
              AuthClaims.extractRole(request), GatewayRequestParams.requirePathParam(request, "id")));
          yield "이의제기 검토 후 복원되었습니다.";
        }
        default -> throw new IllegalArgumentException("지원하지 않는 경로입니다.");
      };
      return ok(result, started, context);
    } catch (BusinessException exception) {
      return ApiErrorResponses.customError(
          DomainErrorHttpMapper.toStatusCode(exception.getErrorCode()),
          exception.getErrorCode(), exception.getMessage(), started);
    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest(ErrorCode.VALID_ERROR.getCode(),
          exception.getMessage(), started);
    } catch (JsonProcessingException exception) {
      return ApiErrorResponses.badRequest(ErrorCode.VALID_ERROR.getCode(),
          "요청 본문 형식이 올바르지 않습니다.", started);
    } catch (Exception exception) {
      return ApiErrorResponses.serverError(ErrorCode.SERVER_ERROR.getCode(),
          "서버 오류가 발생했습니다.", started);
    }
  }

  private static void validate(Object dto) {
    var violations = VALIDATOR.validate(dto);
    if (!violations.isEmpty())
      throw new IllegalArgumentException(ValidationMessages.joinMessages(violations));
  }

  private static PageRequest pageRequest(ApiGwV2RequestAdapter request) {
    int size = PageRequest.parseIntOrClamp(request.queryParam(PageQueryParamNames.SIZE),
        PageRequestDefaults.DEFAULT_SIZE, PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);
    return PageRequest.of(size, request.queryParam(PageQueryParamNames.CURSOR));
  }

  private static APIGatewayV2HTTPResponse ok(Object result, long started, Context context) {
    return ApiSuccessResponses.ok(StandardResponse.ok(result), started,
        context.getAwsRequestId());
  }

}
