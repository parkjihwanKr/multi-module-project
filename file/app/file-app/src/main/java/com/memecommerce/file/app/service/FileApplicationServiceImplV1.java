package com.memecommerce.file.app.service;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.strategy.KeyStrategy;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.service.FileApplicationServiceV1;
import com.memecommerce.file.port.service.FileServiceV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.file.port.usecase.result.PresignResult;
import com.memecommerce.file.port.usecase.command.PresignUploadsCommand;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileApplicationServiceImplV1 implements FileApplicationServiceV1 {

  private final UserOutboundPortV1 userOutboundPort;
  private final PresignServiceV1 presignService;
  private final FileServiceV1 fileService;
  // private final FileRepositoryV1 fileRepository;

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

      String rawType = safe(f.getType());
      if (rawType.isBlank()) rawType = FileConstant.DEFAULT_TYPE;

      String canonicalType = normalizeTypeToCanonical(rawType);
      String productName = safe(f.getProductName());

      // 3) type별 key 구성
      String key;
      try {
        KeyStrategy strategy = KeyStrategy.defaultFor(canonicalType, productName);
        key = strategy.keyFor(pubId, filename);
      } catch (IllegalArgumentException e) {
        // productName required 등 "입력 값 문제"는 INVALID_FILE_META로 통일
        throw new FileCustomException(FileExceptionCode.INVALID_FILE_META, e.getMessage());
      }

      // 4) 각각의 파일을 업로드
      PresignResult one = presignService.presignPutObject(key, mimeType, FileConstant.PRESIGN_TTL);
      items.add(one);
    }

    // 5) 응답
    return PresignResult.batch(items);
  }

  private static String safe(String s) {
    return s == null ? "" : s.trim();
  }

  private static String normalizeTypeToCanonical(String rawType) {
    String t = rawType.trim().toLowerCase(Locale.ROOT);

    if (t.equals(FileConstant.ALIAS_PRODUCT_IMAGE_UNDERSCORE)
        || t.equals(FileConstant.ALIAS_PRODUCT_IMAGES_UNDERSCORE)
        || t.equals(FileConstant.PRODUCT_IMAGE))
      return FileConstant.PRODUCT_IMAGE;

    if (t.equals(FileConstant.ALIAS_PRODUCT_CERT_UNDERSCORE)
        || t.equals(FileConstant.PRODUCT_CERT))
      return FileConstant.PRODUCT_CERT;

    if (t.equals(FileConstant.ALIAS_ROLE_DOC_UNDERSCORE) || t.equals(FileConstant.ROLE_DOC))
      return FileConstant.ROLE_DOC;

    if (t.equals(FileConstant.POST_ASSET) || t.equals(FileConstant.PROFILE_IMAGE))
      return t;

    throw new FileCustomException(
        FileExceptionCode.UNSUPPORTED_TYPE, "Unsupported upload type: " + rawType);
  }
}
