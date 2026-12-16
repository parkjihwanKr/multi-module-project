package com.memecommerce.file.contract.request;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PresignUploadsRequest {
  public static final int MAX_FILES = 10;
  public static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

  private final String sub;
  private final String pubId;
  private final String nickname;
  private final String workflowType;
  private final String workflowPayload;
  private final List<FileItem> files;

  @Builder
  private PresignUploadsRequest(
      String sub,
      String pubId,
      String nickname,
      String workflowType,
      String workflowPayload,
      List<FileItem> files) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.pubId = ValidationAssert.requireNonBlank("pubId", pubId);
    this.nickname = ValidationAssert.requireNonBlank("nickname", nickname);
    this.workflowType = ValidationAssert.requireNonBlank("workflowType", workflowType);
    this.workflowPayload = ValidationAssert.requireNonBlank("workflowPayload", workflowPayload);

    // 2) 리스트 null-safe + empty 금지
    List<FileItem> normalized = normalizeList(files);
    if (normalized.isEmpty()) throw new IllegalArgumentException("files는 비어있을 수 없습니다.");
    if (normalized.size() > MAX_FILES)
      throw new IllegalArgumentException("files 개수가 너무 많습니다. max=" + MAX_FILES);

    // 3) 원소 검증 + 정규화(파일 메타)
    Set<String> clientFileIds = new HashSet<>();
    for (int i = 0; i < normalized.size(); i++) {
      FileItem f = normalized.get(i);
      if (f == null) throw new IllegalArgumentException("files[" + i + "] is null");

      String clientFileId =
          ValidationAssert.requireNonBlank("files[" + i + "].clientFileId", f.clientFileId);
      if (!clientFileIds.add(clientFileId)) {
        throw new IllegalArgumentException("files[" + i + "].clientFileId is duplicated");
      }
      String filename = ValidationAssert.requireNonBlank("files[" + i + "].filename", f.filename);

      Long size = ValidationAssert.requireNonNull("files[" + i + "].size", f.size);
      if (size <= 0) throw new IllegalArgumentException("files[" + i + "].size must be positive");
      if (size > MAX_FILE_SIZE_BYTES)
        throw new IllegalArgumentException(
            "files[" + i + "].size too large. max=" + MAX_FILE_SIZE_BYTES);

      // mime/type/productName은 app에서 default/alias normalize 하므로
      // 여기서는 "있으면 공란 금지" 정도만 선택적으로
      if (f.mimeType != null && f.mimeType.isBlank())
        throw new IllegalArgumentException("files[" + i + "].mimeType blank");
      if (f.type != null && f.type.isBlank())
        throw new IllegalArgumentException("files[" + i + "].type blank");
      if (f.productName != null && f.productName.isBlank())
        throw new IllegalArgumentException("files[" + i + "].productName blank");
      if (f.productId != null && f.productId.isBlank())
        throw new IllegalArgumentException("files[" + i + "].productId blank");
      if (f.memeEmojiId != null && f.memeEmojiId.isBlank())
        throw new IllegalArgumentException("files[" + i + "].memeEmojiId blank");
      if (isProductUploadType(f.type) && (f.productName == null || f.productName.isBlank()))
        throw new IllegalArgumentException(
            "files[" + i + "].productName is required for product uploads");
    }

    this.files = normalized;
  }

  private static <T> List<T> normalizeList(List<T> v) {
    return v == null ? Collections.emptyList() : v;
  }

  private static boolean isProductUploadType(String type) {
    return "product-image".equalsIgnoreCase(type) || "product-cert".equalsIgnoreCase(type);
  }

  @Getter
  @Builder
  public static class FileItem {
    private final String clientFileId;
    private final String filename;
    private final String mimeType;
    private final Long size;
    private final String type;
    private final String productName;
    private final String productId;
    private final String memeEmojiId;

    public static FileItem of(
        String clientFileId,
        String fileName,
        String mimeType,
        Long size,
        String type,
        String productName,
        String productId,
        String memeEmojiId) {
      return PresignUploadsRequest.FileItem.builder()
          .clientFileId(clientFileId)
          .filename(fileName)
          .mimeType(mimeType) // null이면 app에서 기본값 처리
          .size(size)
          .type(type) // null이면 app에서 기본값/검증 처리
          .productName(productName)
          .productId(productId)
          .memeEmojiId(memeEmojiId)
          .build();
    }
  }
}
