package com.memecommerce.file.app;

import com.memecommerce.file.contract.app.FileApplicationServiceV1;
import com.memecommerce.file.app.converter.FileUploadWorkflowPayloadConverter;
import com.memecommerce.file.contract.request.PresignUploadsRequest;
import com.memecommerce.file.contract.response.PresignResponse;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.policy.FileUploadPolicy;
import com.memecommerce.file.port.service.FileUploadWorkflowPortV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.file.port.usecase.result.PresignResult;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileApplicationServiceImplV1 implements FileApplicationServiceV1 {

  private final PresignServiceV1 presignService;
  private final FileUploadWorkflowPortV1 fileUploadWorkflowPort;
  private final FileUploadWorkflowPayloadConverter workflowPayloadConverter;

  @Override
  public PresignResponse presign(PresignUploadsRequest request) {
    // 1) REQUEST authorizer가 검증해 전달한 pubId를 사용한다.
    String pubId = request.getPubId();

    // 2) 알맞는 S3 업로드 형식으로 수정
    List<PresignResponse> items = new ArrayList<>();
    Map<String, FileUploadWorkflowPayloadConverter.PresignedObject> objectByClientFileId =
        new LinkedHashMap<>();
    for (PresignUploadsRequest.FileItem f : request.getFiles()) {
      String filename = safe(f.getFilename()); // filename은 이미 non-blank 보장

      String productName = safe(f.getProductName());
      String productId = safe(f.getProductId());
      String mimeType = FileUploadPolicy.validateAndNormalize(
          f.getType(), filename, f.getMimeType(), f.getSize());

      // 3) type별 key를 구성도 해야하고, 여기서 private/public bucket으로의 이동 전략도 정해야할 듯?
      String key;
      KeyStrategy strategy = null;
      try {
        strategy = KeyStrategy.defaultFor(f.getType(), productName);
        key = isProductUpload(f.getType()) && !productId.isEmpty()
            ? productFinalKey(pubId, productId, filename, f.getType())
            : strategy.keyFor(pubId, filename);
      } catch (IllegalArgumentException e) {
        // productName required 등 "입력 값 문제"는 INVALID_FILE_META로 통일
        throw new FileCustomException(FileExceptionCode.INVALID_FILE_META, e.getMessage());
      }

      // 4) 각각의 파일을 업로드
      PresignResponse response = null;
      if (strategy.isPublic()) {
        PresignResult result = presignService.putPublicObject(
            key, mimeType, f.getSize(), FileConstant.PRESIGN_TTL);
        response = PresignResponse.of(result.getUrl(), result.getKey(), result.getHeaders());
      } else {
        PresignResult result = presignService.putPrivateObject(
            key, mimeType, f.getSize(), FileConstant.PRESIGN_TTL);
        response = PresignResponse.of(result.getUrl(), result.getKey(), result.getHeaders());
      }

      items.add(response);
      objectByClientFileId.put(
          f.getClientFileId(),
          new FileUploadWorkflowPayloadConverter.PresignedObject(
              response.getKey(), mimeType, f.getSize(), filename));
    }

    // 5) 실제 object key와 workflow를 outbox에 저장
    String uploadIntentId = UUID.randomUUID().toString();
    String workflowPayload = workflowPayloadConverter.bindActualObjectKeys(
        request.getWorkflowType(),
        request.getWorkflowPayload(),
        request.getSub(),
        request.getPubId(),
        request.getNickname(),
        objectByClientFileId);
    fileUploadWorkflowPort.createWaitingForUpload(
        uploadIntentId,
        request.getSub(),
        request.getWorkflowType(),
        workflowPayload,
        items.stream().map(PresignResponse::getKey).toList());

    // 6) presign URL과 workflow 식별자 응답
    return PresignResponse.batch(items, uploadIntentId);
  }

  private static String safe(String s) {
    return s == null ? "" : s.trim();
  }

  private static boolean isProductUpload(String type) {
    return "product-image".equalsIgnoreCase(type)
        || "product-cert".equalsIgnoreCase(type);
  }

  private static String productFinalKey(String pubId, String productId, String filename, String type) {
    try {
      UUID.fromString(productId);
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("productId must be a UUID", exception);
    }

    String ymPath = YearMonth.now(ZoneOffset.UTC).toString().replace('-', '/');
    String objectName = UUID.randomUUID() + extension(filename);
    if ("product-image".equalsIgnoreCase(type)) {
      return "public/users/%s/products/%s/images/%s/%s"
          .formatted(pubId, productId, ymPath, objectName);
    }
    return "private/certs/users/%s/products/%s/%s/%s"
        .formatted(pubId, productId, ymPath, objectName);
  }

  private static String extension(String filename) {
    int dot = filename.lastIndexOf('.');
    return dot < 0 ? "" : filename.substring(dot).toLowerCase();
  }
}
