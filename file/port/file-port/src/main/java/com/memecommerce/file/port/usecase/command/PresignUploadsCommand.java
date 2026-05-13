package com.memecommerce.file.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.FileType;
import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PresignUploadsCommand {
  private final String sub;
  private final List<FileItem> files;

  @Builder
  private PresignUploadsCommand(String sub, List<FileItem> files) {
    // 1) 필수값
    this.sub = DomainAssert.requireNonBlank("sub", sub);

    // 2) 리스트 null-safe + empty 금지
    List<FileItem> normalized = normalizeList(files);
    if (normalized.isEmpty())
      throw new IllegalArgumentException("files는 비어있을 수 없습니다.");
    if (normalized.size() > FileConstant.MAX_FILES)
      throw new IllegalArgumentException("files 개수가 너무 많습니다. max=" + FileConstant.MAX_FILES);

    // 3) 원소 검증 + 정규화(파일 메타)
    for (int i = 0; i < normalized.size(); i++) {
      FileItem f = normalized.get(i);
      if (f == null) throw new IllegalArgumentException("files[" + i + "] is null");

      String filename
          = DomainAssert.requireNonBlank("files[" + i + "].filename", f.filename);

      Long size = DomainAssert.requireNonNull("files[" + i + "].size", f.size);
      if (size <= 0)
        throw new IllegalArgumentException("files[" + i + "].size must be positive");
      if (size > FileConstant.MAX_FILE_SIZE_BYTES)
        throw new IllegalArgumentException(
            "files[" + i + "].size too large. max=" + FileConstant.MAX_FILE_SIZE_BYTES);

      // mime/type/productName은 app에서 default/alias normalize 하므로
      // 여기서는 "있으면 공란 금지" 정도만 선택적으로
      if (f.mimeType != null && f.mimeType.isBlank())
        throw new IllegalArgumentException("files[" + i + "].mimeType blank");
      if (f.type != null)
        throw new IllegalArgumentException("files[" + i + "].type blank");
      if (f.productName != null && f.productName.isBlank())
        throw new IllegalArgumentException("files[" + i + "].productName blank");
    }

    this.files = normalized;
  }

  private static <T> List<T> normalizeList(List<T> v) {
    return v == null ? Collections.emptyList() : v;
  }

  @Getter
  @Builder
  public static class FileItem {
    private final String filename;
    private final String mimeType;
    private final Long size;
    private final FileType type;
    private final String productName;

    public static FileItem of(
        String fileName, String mimeType, Long size, String type, String productName){
      return PresignUploadsCommand.FileItem.builder()
          .filename(fileName)
          .mimeType(mimeType)                 // null이면 app에서 기본값 처리
          .size(size)
          .type(FileType.from(type))          // null이면 app에서 기본값/검증 처리
          .productName(productName)
          .build();
    }
  }
}
