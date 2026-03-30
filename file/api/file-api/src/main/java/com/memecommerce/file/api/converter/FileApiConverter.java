package com.memecommerce.file.api.converter;

import com.memecommerce.file.api.dto.FileRequestDto.PresignDto;
import com.memecommerce.file.api.dto.FileRequestDto.PresignFileDto;
import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.port.usecase.command.PresignUploadsCommand;
import java.util.List;
import java.util.stream.Collectors;

public class FileApiConverter {

  public static PresignUploadsCommand toPresignUploadsCommand(PresignDto dto, String sub) {
    if (dto == null || dto.getFiles() == null || dto.getFiles().isEmpty()) {
      throw new IllegalArgumentException("files is required");
    }

    List<PresignUploadsCommand.FileItem> items = dto.getFiles().stream()
        .map(FileApiConverter::toFileItem)
        .collect(Collectors.toList());

    return PresignUploadsCommand.builder()
        .sub(sub)
        .files(items)
        .build();
  }

  private static PresignUploadsCommand.FileItem toFileItem(PresignFileDto f) {
    String mimeType = normalizeBlankToNull(f.getMimeType());
    String type = normalizeBlankToNull(f.getType());
    String productName = normalizeBlankToNull(f.getProductName());

    return PresignUploadsCommand.FileItem.builder()
        .filename(f.getFilename())
        .mimeType(mimeType)                 // null이면 app에서 기본값 처리
        .size(f.getSize() == null ? 0L : f.getSize())
        .type(FileType.from(type))          // null이면 app에서 기본값/검증 처리
        .productName(productName)
        .build();
  }

  private static String normalizeBlankToNull(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
