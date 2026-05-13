package com.memecommerce.file.api.converter;

import com.memecommerce.file.api.dto.FileRequestDto.PresignDto;
import com.memecommerce.file.api.dto.FileRequestDto.PresignFileDto;
import com.memecommerce.file.port.usecase.command.PresignUploadsCommand;
import com.memecommerce.file.port.usecase.command.PresignUploadsCommand.FileItem;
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

    return FileItem.of(f.getFilename(), mimeType, f.getSize(), type, productName);
  }

  private static String normalizeBlankToNull(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
