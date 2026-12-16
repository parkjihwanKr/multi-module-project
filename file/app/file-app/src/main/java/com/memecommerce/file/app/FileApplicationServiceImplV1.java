package com.memecommerce.file.app;

import com.memecommerce.file.app.converter.FileUploadWorkflowPayloadConverter;
import com.memecommerce.file.contract.app.FileApplicationServiceV1;
import com.memecommerce.file.contract.request.PresignUploadsRequest;
import com.memecommerce.file.contract.response.PresignResponse;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.policy.FileUploadPolicy;
import com.memecommerce.file.domain.policy.EmojiArchiveUpload;
import com.memecommerce.file.port.service.FileUploadWorkflowPortV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.file.port.usecase.result.PresignResult;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.memecommerce.settlement.port.export.SettlementConsentOutboundPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileApplicationServiceImplV1 implements FileApplicationServiceV1 {

  private final PresignServiceV1 presignService;
  private final FileUploadWorkflowPortV1 fileUploadWorkflowPort;
  private final FileUploadWorkflowPayloadConverter workflowPayloadConverter;
  private final SettlementConsentOutboundPortV1 settlementConsent;

  public FileApplicationServiceImplV1(PresignServiceV1 presignService, FileUploadWorkflowPortV1 fileUploadWorkflowPort,
      FileUploadWorkflowPayloadConverter workflowPayloadConverter) {
    this(presignService, fileUploadWorkflowPort, workflowPayloadConverter, userId -> true);
  }

  @Override
  public PresignResponse presign(PresignUploadsRequest request) {
    if ("PRODUCT_DRAFT_CREATE".equals(request.getWorkflowType())
        || "EMOJI_DRAFT_CREATE".equals(request.getWorkflowType())) {
      settlementConsent.requireSubmissionConsent(request.getSub());
    }
    validateEmojiArchiveFiles(request);
    // 업로드 URL이나 outbox를 만들기 전에 상품 옵션 정책을 검증한다.
    workflowPayloadConverter.validateProductOptions(request.getWorkflowType(), request.getWorkflowPayload());
    if ("PROMOTION_SUBMIT_FINAL_IMAGE".equals(request.getWorkflowType())
        && (request.getFiles().size() != 2 || request.getFiles().stream().anyMatch(
            file -> !"promotion-image".equals(file.getType())))) {
      throw FileCustomException.invalidArgument("프로모션은 PROMOTION_IMAGE 파일 2개가 필요합니다.");
    }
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
      String memeEmojiId = safe(f.getMemeEmojiId());
      String mimeType =
          FileUploadPolicy.validateAndNormalize(
              f.getType(), filename, f.getMimeType(), f.getSize());

      // 3) 파일 유형별 S3 키와 공개 여부를 결정한다.
      String key;
      KeyStrategy strategy = null;
      try {
        if (!EmojiArchiveUpload.TYPE.equals(f.getType())) {
          strategy = KeyStrategy.defaultFor(f.getType(), productName);
        }
        key =
            strategy == null ? EmojiArchiveUpload.newKey(pubId)
                : isProductUpload(f.getType()) && !productId.isEmpty()
                ? productFinalKey(pubId, productId, filename, f.getType())
                : isMemeEmojiUpload(f.getType()) && !memeEmojiId.isEmpty()
                    ? strategy.keyFor(memeEmojiId, filename)
                    : strategy.keyFor(pubId, filename);
      } catch (IllegalArgumentException e) {
        // productName required 등 "입력 값 문제"는 INVALID_FILE_META로 통일
        throw new FileCustomException(FileExceptionCode.INVALID_FILE_META, e.getMessage());
      }

      // 4) 각 파일의 업로드 URL을 발급한다.
      PresignResponse response = null;
      if (strategy != null && strategy.isPublic()) {
        PresignResult result =
            presignService.putPublicObject(key, mimeType, f.getSize(), FileConstant.PRESIGN_TTL);
        response = PresignResponse.of(result.getUrl(), result.getKey(), result.getHeaders());
      } else {
        PresignResult result =
            presignService.putPrivateObject(key, mimeType, f.getSize(), FileConstant.PRESIGN_TTL);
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
    String workflowPayload =
        workflowPayloadConverter.bindActualObjectKeys(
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
    return "product-image".equalsIgnoreCase(type) || "product-cert".equalsIgnoreCase(type);
  }

  private static void validateEmojiArchiveFiles(PresignUploadsRequest request) {
    long archiveCount = request.getFiles().stream()
        .filter(file -> EmojiArchiveUpload.TYPE.equals(file.getType())).count();
    if (archiveCount == 0) return;

    String coverType = switch (request.getWorkflowType()) {
      case "EMOJI_DRAFT_CREATE" -> FileConstant.EMOJI_DRAFT_IMAGE;
      case "SUBMIT_MEME_EMOJI_PACK" -> FileConstant.MEME_EMOJI_IMAGE;
      default -> throw FileCustomException.invalidArgument("이 업로드에서는 이모지 ZIP을 사용할 수 없습니다.");
    };
    if (archiveCount != 1 || request.getFiles().size() != 2 || request.getFiles().stream()
        .noneMatch(file -> coverType.equals(file.getType()))) {
      throw FileCustomException.invalidArgument("대표 이미지 1장과 ZIP 파일 1개를 선택해 주세요.");
    }
  }

  private static boolean isMemeEmojiUpload(String type) {
    return "meme-emoji-image".equalsIgnoreCase(type);
  }

  private static String productFinalKey(
      String pubId, String productId, String filename, String type) {
    try {
      UUID.fromString(productId);
    } catch (IllegalArgumentException exception) {
      throw FileCustomException.invalidArgument("productId must be a UUID", exception);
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
