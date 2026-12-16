package com.memecommerce.file.adapters.lambda.create;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.CustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.response.StandardResponse;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.response.ErrorCode;
import com.memecommerce.file.api.converter.FileApiConverter;
import com.memecommerce.file.api.dto.RegisterUploadedFilesRequestDto;
import com.memecommerce.file.api.dto.RegisterUploadedFilesResponseDto;
import com.memecommerce.file.port.create.service.FileCommandServiceV1;
import com.memecommerce.file.port.create.usecase.command.CreateFileCommand;
import com.memecommerce.file.wiring.create.CreateFileWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.lambda.http.auth.AuthClaims;
import com.memecommerce.platform.lambda.http.contract.header.GatewayHttpRequest;
import com.memecommerce.platform.lambda.http.gateway.ApiGwV2RequestAdapter;
import com.memecommerce.platform.lambda.http.response.ApiErrorResponses;
import com.memecommerce.platform.lambda.http.response.ApiSuccessResponses;
import com.memecommerce.platform.lambda.http.response.GatewayHttpResponse;
import com.memecommerce.platform.lambda.http.response.GatewayResponsesV2;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/*
 * Lambda name : register-uploaded-files-handler-${DeployEnv}
 * Route Path  : "POST /v1/uploads"
 */
@Slf4j
public final class RegisterUploadedFilesHandler
    implements RequestHandler<APIGatewayV2HTTPEvent, APIGatewayV2HTTPResponse> {

  private final FileCommandServiceV1 applicationService;

  public RegisterUploadedFilesHandler() {
    this.applicationService = null;
  }

  public RegisterUploadedFilesHandler(FileCommandServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public APIGatewayV2HTTPResponse handleRequest(APIGatewayV2HTTPEvent event, Context context) {
    long startedAtNanos = System.nanoTime();

    try {
      if (event == null) {
        throw new IllegalArgumentException("event is required");
      }

      GatewayHttpRequest request = new ApiGwV2RequestAdapter(event);
      if ("OPTIONS".equalsIgnoreCase(request.method())) {
        return GatewayResponsesV2.toGateway(GatewayHttpResponse.noContentWithCreds());
      }

      String sub = AuthClaims.extractSub(request);
      if (sub == null || sub.isBlank()) {
        return ApiErrorResponses.forbidden(
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getErrorCode(),
            GlobalExceptionCode.NOT_EXIST_SUB_DATA.getMessage(),
            startedAtNanos);
      }

      RegisterUploadedFilesRequestDto body = parseBody(request.body());
      List<String> validationMessages = validate(body);
      if (!validationMessages.isEmpty()) {
        return ApiErrorResponses.badRequest(
            "VALIDATION_ERROR", String.join("; ", validationMessages), startedAtNanos);
      }

      List<String> fileIds =
          FileApiConverter.toCreateFileCommands(sub, body).stream().map(this::create).toList();

      StandardResponse<RegisterUploadedFilesResponseDto> payload =
          StandardResponse.ok(RegisterUploadedFilesResponseDto.of(fileIds));
      return ApiSuccessResponses.ok(
          payload, startedAtNanos, (context == null ? null : context.getAwsRequestId()));
    } catch (BusinessException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (IllegalArgumentException exception) {
      log.warn("Register uploaded files invalid request: {}", exception.getMessage());
      return ApiErrorResponses.badRequest(
          ErrorCode.BAD_REQUEST.getCode(), exception.getMessage(), startedAtNanos);
    } catch (CustomException exception) {
      return ApiErrorResponses.from(exception, startedAtNanos);
    } catch (RuntimeException exception) {
      log.error("Register uploaded files handler failed", exception);
      return ApiErrorResponses.unexpected(exception, startedAtNanos);
    }
  }

  private String create(CreateFileCommand command) {
    return fileCommandService().create(command);
  }

  private FileCommandServiceV1 fileCommandService() {
    if (applicationService != null) {
      return applicationService;
    }
    return LazyHolder.FILE_COMMAND_SERVICE;
  }

  private static RegisterUploadedFilesRequestDto parseBody(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("request body is required");
    }

    try {
      return objectMapper().readValue(body, RegisterUploadedFilesRequestDto.class);
    } catch (Exception exception) {
      throw new IllegalArgumentException("요청 본문을 읽을 수 없습니다.", exception);
    }
  }

  private static ObjectMapper objectMapper() {
    return LazyHolder.MAPPER;
  }

  private static List<String> validate(RegisterUploadedFilesRequestDto dto) {
    List<String> messages = new ArrayList<>();
    if (dto == null) {
      messages.add("요청 본문은 필수입니다.");
      return messages;
    }

    List<RegisterUploadedFilesRequestDto.FileItemDto> files = dto.getFiles();
    if (files == null || files.isEmpty()) {
      messages.add("files는 1~10개여야 합니다.");
      return messages;
    }
    if (files.size() > 10) {
      messages.add("files는 1~10개여야 합니다.");
    }

    for (int i = 0; i < files.size(); i++) {
      RegisterUploadedFilesRequestDto.FileItemDto file = files.get(i);
      String prefix = "files[" + i + "]";
      if (file == null) {
        messages.add(prefix + "는 필수입니다.");
        continue;
      }
      requireNonBlank(messages, prefix + ".pubId", file.getPubId());
      requireNonBlank(messages, prefix + ".key", file.getKey());
      requireNonBlank(messages, prefix + ".originalFilename", file.getOriginalFilename());
      requireNonBlank(messages, prefix + ".mimeType", file.getMimeType());
      requireNonBlank(messages, prefix + ".type", file.getType());
      if (file.getSize() == null || file.getSize() < 1) {
        messages.add(prefix + ".size는 1 이상이어야 합니다.");
      }
    }
    return messages;
  }

  private static void requireNonBlank(List<String> messages, String fieldName, String value) {
    if (value == null || value.isBlank()) {
      messages.add(fieldName + "는 필수입니다.");
    }
  }

  private static final class LazyHolder {
    private static final ObjectMapper MAPPER = JsonMapperFactory.defaultMapper();
    private static final FileCommandServiceV1 FILE_COMMAND_SERVICE = CreateFileWiring.service();
  }
}
