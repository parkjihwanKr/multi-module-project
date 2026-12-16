package com.memecommerce.file.api.converter;

import com.memecommerce.file.api.dto.FileRequestDto.PresignDto;
import com.memecommerce.file.api.dto.FileRequestDto.PresignFileDto;
import com.memecommerce.file.api.dto.RegisterUploadedFilesRequestDto;
import com.memecommerce.file.contract.request.PresignUploadsRequest;
import com.memecommerce.file.contract.request.PresignUploadsRequest.FileItem;
import com.memecommerce.file.port.create.usecase.command.CreateFileCommand;
import java.util.List;
import java.util.stream.Collectors;

public class FileApiConverter {

  public static PresignUploadsRequest toPresignUploadsRequest(
      PresignDto dto, String sub, String pubId, String nickname) {
    if (dto == null || dto.getFiles() == null || dto.getFiles().isEmpty()) {
      throw new IllegalArgumentException("files is required");
    }

    List<PresignUploadsRequest.FileItem> items =
        dto.getFiles().stream().map(FileApiConverter::toFileItem).collect(Collectors.toList());

    return PresignUploadsRequest.builder()
        .sub(sub)
        .pubId(pubId)
        .nickname(nickname)
        .workflowType(dto.getWorkflowType())
        .workflowPayload(dto.getWorkflowPayload())
        .files(items)
        .build();
  }

  private static PresignUploadsRequest.FileItem toFileItem(PresignFileDto f) {
    String mimeType = normalizeBlankToNull(f.getMimeType());
    String type = normalizeBlankToNull(f.getType());
    String productName = normalizeBlankToNull(f.getProductName());
    String productId = normalizeBlankToNull(f.getProductId());
    String memeEmojiId = normalizeBlankToNull(f.getMemeEmojiId());

    return FileItem.of(
        f.getClientFileId(),
        f.getFilename(),
        mimeType,
        f.getSize(),
        type,
        productName,
        productId,
        memeEmojiId);
  }

  public static List<CreateFileCommand> toCreateFileCommands(
      String sub, RegisterUploadedFilesRequestDto dto) {
    if (dto == null || dto.getFiles() == null || dto.getFiles().isEmpty()) {
      throw new IllegalArgumentException("files is required");
    }

    return dto.getFiles().stream()
        .map(file -> toCreateFileCommand(sub, file))
        .collect(Collectors.toList());
  }

  private static CreateFileCommand toCreateFileCommand(
      String sub, RegisterUploadedFilesRequestDto.FileItemDto file) {
    return CreateFileCommand.of(
        sub,
        file.getPubId(),
        file.getKey(),
        file.getOriginalFilename(),
        file.getMimeType(),
        file.getSize(),
        file.getType(),
        file.getProductName());
  }

  private static String normalizeBlankToNull(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
