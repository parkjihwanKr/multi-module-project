package com.memecommerce.file.api.converter;

import com.memecommerce.file.api.dto.FileRequestDto.PresignDto;
import com.memecommerce.file.api.dto.FileRequestDto.PresignFileDto;
import com.memecommerce.file.contract.request.PresignUploadsRequest;
import com.memecommerce.file.contract.request.PresignUploadsRequest.FileItem;
import java.util.List;
import java.util.stream.Collectors;

public class FileApiConverter {

  public static PresignUploadsRequest toPresignUploadsRequest(PresignDto dto, String sub) {
    if (dto == null || dto.getFiles() == null || dto.getFiles().isEmpty()) {
      throw new IllegalArgumentException("files is required");
    }

    List<PresignUploadsRequest.FileItem> items = dto.getFiles().stream()
        .map(FileApiConverter::toFileItem)
        .collect(Collectors.toList());

    return PresignUploadsRequest.builder()
        .sub(sub)
        .files(items)
        .build();
  }

  private static PresignUploadsRequest.FileItem toFileItem(PresignFileDto f) {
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
