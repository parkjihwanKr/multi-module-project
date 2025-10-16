package com.memecommerce.user.api.utils;

import com.memecommerce.common.aws.AwsClients;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.Tag;
import software.amazon.awssdk.services.s3.model.Tagging;

public final class FileUtils {

  // 정책은 필요 시 외부에서 주입 가능하게 바꿔도 됨
  private static final Set<String> ALLOWED_CT = Set.of("image/png", "image/jpeg", "application/pdf");
  private static final long MAX_BYTES = 10 * 1024 * 1024L; // 10MB (정책에 맞춰 조정)

  /** 업로드된 파일을 검증하고(존재/타입/크기), 태깅 후 메타를 반환한다. (1~3개 제한) */
  public static List<UploadedFile> validateAndTagFiles(
      List<String> fileKeys, String bucket, String userSub) {

    if (fileKeys == null || fileKeys.isEmpty() || fileKeys.size() > 3) {
      throw new IllegalArgumentException("1~3 files required");
    }

    List<UploadedFile> out = new ArrayList<>(fileKeys.size());
    for (String key : fileKeys) {
      HeadObjectResponse head = AwsClients.S3.headObject(b -> b.bucket(bucket).key(key));
      String ct = head.contentType();
      long size = head.contentLength();

      if (!isAllowed(ct, size)) {
        throw new IllegalArgumentException("Invalid file: " + key + " (ct=" + ct + ", size=" + size + ")");
      }

      // (옵션) 태깅
      AwsClients.S3.putObjectTagging(b -> b
          .bucket(bucket)
          .key(key)
          .tagging(Tagging.builder()
              .tagSet(
                  Tag.builder().key("userSub").value(userSub).build(),
                  Tag.builder().key("purpose").value("role-change").build()
              ).build()
          ));

      out.add(new UploadedFile(key, ct, size));
    }
    return out;
  }

  private static boolean isAllowed(String ct, long size) {
    return ct != null && ALLOWED_CT.contains(ct) && size > 0 && size <= MAX_BYTES;
  }

  /** 유틸 결과로 돌려줄 최소 메타 모델 */
  public record UploadedFile(String key, String contentType, long size) {}

  public static boolean isNotEmptyAndSizeGreaterThanInput(
      List<String> fileKeys, int input){
    return !fileKeys.isEmpty() && fileKeys.size() <= input;
  }
}
