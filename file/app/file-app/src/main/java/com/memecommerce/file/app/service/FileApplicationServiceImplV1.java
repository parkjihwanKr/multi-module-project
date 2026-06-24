package com.memecommerce.file.app.service;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.file.port.usecase.command.PresignUploadsCommand;
import com.memecommerce.file.port.usecase.result.PresignResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileApplicationServiceImplV1 implements FileApplicationServiceV1 {

  private final UserQueryOutboundPortV1 userOutboundPort;
  private final PresignServiceV1 presignService;

  @Override
  public PresignResult presign(PresignUploadsCommand command) {
    // 1) S3 업로드를 위한 pubId 찾기
    String pubId = userOutboundPort.getPubId(command.getSub());

    // 2) 알맞는 S3 업로드 형식으로 수정
    List<PresignResult> items = new ArrayList<>();
    for (PresignUploadsCommand.FileItem f : command.getFiles()) {
      String filename = safe(f.getFilename()); // filename은 이미 non-blank 보장

      String mimeType = safe(f.getMimeType());
      if (mimeType.isBlank()) mimeType = FileConstant.DEFAULT_MIME_TYPE;

      String productName = safe(f.getProductName());

      // 3) type별 key를 구성도 해야하고, 여기서 private/public bucket으로의 이동 전략도 정해야할 듯?
      String key;
      KeyStrategy strategy = null;
      try {
        strategy = KeyStrategy.defaultFor(f.getType(), productName);
        key = strategy.keyFor(pubId, filename);
      } catch (IllegalArgumentException e) {
        // productName required 등 "입력 값 문제"는 INVALID_FILE_META로 통일
        throw new FileCustomException(FileExceptionCode.INVALID_FILE_META, e.getMessage());
      }

      // 4) 각각의 파일을 업로드
      PresignResult result = null;
      if (strategy.isPublic())
        result = presignService.putPublicObject(key, mimeType, FileConstant.PRESIGN_TTL);
      else
        result = presignService.putPrivateObject(key, mimeType, FileConstant.PRESIGN_TTL);
      items.add(result);
    }

    // 5) 응답
    return PresignResult.batch(items);
  }

  private static String safe(String s) {
    return s == null ? "" : s.trim();
  }
}
