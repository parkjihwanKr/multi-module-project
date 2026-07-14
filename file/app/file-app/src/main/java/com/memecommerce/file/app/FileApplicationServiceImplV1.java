package com.memecommerce.file.app;

import com.memecommerce.file.contract.app.FileApplicationServiceV1;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.policy.FileUploadPolicy;
import com.memecommerce.file.contract.request.PresignUploadsRequest;
import com.memecommerce.file.contract.response.PresignResponse;
import com.memecommerce.file.port.service.PresignServiceV1;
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
  public PresignResponse presign(PresignUploadsRequest request) {
    // 1) S3 업로드를 위한 pubId 찾기
    String pubId = userOutboundPort.getPubId(request.getSub());

    // 2) 알맞는 S3 업로드 형식으로 수정
    List<PresignResponse> items = new ArrayList<>();
    for (PresignUploadsRequest.FileItem f : request.getFiles()) {
      String filename = safe(f.getFilename()); // filename은 이미 non-blank 보장

      String productName = safe(f.getProductName());
      String mimeType = FileUploadPolicy.validateAndNormalize(
          f.getType(), filename, f.getMimeType(), f.getSize());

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
    }

    // 5) 응답
    return PresignResponse.batch(items);
  }

  private static String safe(String s) {
    return s == null ? "" : s.trim();
  }
}
