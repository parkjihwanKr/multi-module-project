package com.memecommerce.file.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.file.api.converter.FileApiConverter;
import com.memecommerce.file.api.dto.FileRequestDto;
import com.memecommerce.file.contract.app.FileApplicationServiceV1;
import com.memecommerce.file.contract.response.PresignResponse;
import com.memecommerce.file.wiring.FileWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

// 요청 경로: "POST /v1/uploads/presign"
// Lambda 함수명: uploads-presign-handler
@Slf4j
public class UploadsPresignHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final FileApplicationServiceV1 applicationService;
  private final ObjectMapper objectMapper;

  public UploadsPresignHandler() {
    this(FileWiring.fileApplicationService(), JsonMapperFactory.defaultMapper());
  }

  public UploadsPresignHandler(FileApplicationServiceV1 applicationService) {
    this(applicationService, JsonMapperFactory.defaultMapper());
  }

  UploadsPresignHandler(FileApplicationServiceV1 applicationService, ObjectMapper objectMapper) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
    this.objectMapper = objectMapper;
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context ctx) {
    long startedAtNanos = System.nanoTime();

    try {
      GatewayHttpRequest req = new ApiGwV2RequestAdapter(event);

      String sub = AuthClaims.extractSub(req);
      String pubId = AuthClaims.extractPubId(req);
      String nickname = AuthClaims.extractNickname(req);
      if (sub == null
          || sub.isBlank()
          || pubId == null
          || pubId.isBlank()
          || nickname == null
          || nickname.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }

      FileRequestDto.PresignDto dto = parsePresignDto(req.body());

      List<String> validationMessages = validatePresignDto(dto);
      if (!validationMessages.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALID-ERROR", String.join(", ", validationMessages), startedAtNanos);
      }

      if ("PROMOTION_SUBMIT_FINAL_IMAGE".equals(dto.getWorkflowType())) {
        String role = AuthClaims.extractRole(req);
        if (!"ILLUSTRATOR".equals(role) && !"ROLE_ILLUSTRATOR".equals(role)) {
          return ApiErrorResponses.forbidden("FORBIDDEN", "일러스트레이터만 프로모션 이미지를 제출할 수 있습니다.", startedAtNanos);
        }
      }

      PresignResponse presignResponse =
          applicationService.presign(
              FileApiConverter.toPresignUploadsRequest(dto, sub, pubId, nickname));

      StandardResponse<PresignResponse> payload = StandardResponse.ok(presignResponse);
      return ApiSuccessResponses.ok(payload, startedAtNanos, ctx.getAwsRequestId());

    } catch (BusinessException exception) {
      String errorCode = exception.getErrorCode();

      log.warn("presign business error. code={}, message={}", errorCode, exception.getMessage());

      return ApiErrorResponses.customError(
          exception.getStatus(), errorCode, exception.getMessage(), startedAtNanos);

    } catch (JsonProcessingException exception) {
      log.warn("presign request parsing failed", exception);

      return ApiErrorResponses.badRequest(
          "VALID-ERROR", "파일 업로드 요청 형식이 올바르지 않습니다.", startedAtNanos);

    } catch (IllegalArgumentException exception) {
      return ApiErrorResponses.badRequest("VALID-ERROR", exception.getMessage(), startedAtNanos);

    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (Exception exception) {
      log.error("presign fatal error", exception);

      return ApiErrorResponses.serverError(
          "SERVER-ERROR", "파일 업로드 URL 생성 중 오류가 발생했습니다.", startedAtNanos);
    }
  }

  private static List<String> validatePresignDto(FileRequestDto.PresignDto dto) {
    List<String> messages = new ArrayList<>();

    if (dto == null) {
      messages.add("요청 본문은 필수입니다.");
      return messages;
    }

    List<FileRequestDto.PresignFileDto> files = dto.getFiles();

    if (files == null) {
      messages.add("files는 필수입니다.");
      return messages;
    }

    if (files.isEmpty() || files.size() > 10) {
      messages.add("files는 1~10개여야 합니다.");
      return messages;
    }

    for (int i = 0; i < files.size(); i++) {
      FileRequestDto.PresignFileDto file = files.get(i);
      int index = i + 1;

      if (file == null) {
        messages.add("files[" + index + "]는 필수입니다.");
        continue;
      }

      if (isBlank(file.getClientFileId())) {
        messages.add("files[" + index + "].clientFileId는 필수입니다.");
      }

      if (isBlank(file.getFilename())) {
        messages.add("files[" + index + "].filename은 필수입니다.");
      }

      if (isBlank(file.getMimeType())) {
        messages.add("files[" + index + "].mimeType은 필수입니다.");
      }

      if (file.getSize() == null) {
        messages.add("files[" + index + "].size는 필수입니다.");
      } else if (file.getSize() < 1) {
        messages.add("files[" + index + "].size는 1 이상이어야 합니다.");
      }

      if (isBlank(file.getType())) {
        messages.add("files[" + index + "].type은 필수입니다.");
      }

      if (isProductUploadType(file.getType()) && isBlank(file.getProductName())) {
        messages.add("files[" + index + "].productName is required for product uploads");
      }
    }

    return messages;
  }

  private FileRequestDto.PresignDto parsePresignDto(String body) throws JsonProcessingException {
    JsonNode request = objectMapper.readTree(body);
    JsonNode files = request.path("files");

    if (files.isArray()) {
      for (JsonNode file : files) {
        if (file instanceof ObjectNode fileNode) {
          // 기존 프런트의 파일 메타 중복 필드를 호환 처리한다. 대표 이미지 여부는 workflowPayload에서만 사용한다.
          fileNode.remove("isPrimary");
        }
      }
    }

    return objectMapper.treeToValue(request, FileRequestDto.PresignDto.class);
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private static boolean isProductUploadType(String type) {
    return "product-image".equalsIgnoreCase(type) || "product-cert".equalsIgnoreCase(type);
  }
}
