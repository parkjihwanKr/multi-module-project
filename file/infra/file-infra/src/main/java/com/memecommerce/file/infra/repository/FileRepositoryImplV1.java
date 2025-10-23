// FileRepositoryImplV1.java
package com.memecommerce.file.infra.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.repository.FileRepositoryV1;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

public class FileRepositoryImplV1 implements FileRepositoryV1 {
  private final DynamoDbTable<UploadFile> table;

  // 핸들러와 동일한 버킷 사용(없으면 기본값)
  private static final String ROLE_FILES_BUCKET =
      Optional.ofNullable(System.getenv("ROLE_FILES_BUCKET"))
          .orElse("meme-commerce-bucket");

  private static final Pattern UUID_RE = Pattern.compile(
      "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

  public FileRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(UploadFile.class));
  }

  @Override
  public void createOneByUserRole(String userSub, List<String> fileKeyList) {
    // 0) 입력 검증
    if (userSub == null || userSub.isBlank())
      throw new IllegalArgumentException("sub is required");
    if (fileKeyList == null || fileKeyList.isEmpty() || fileKeyList.size() > 3)
      throw new IllegalArgumentException("1~3 fileKeys required");

    // 1) 기존(해당 userSub) 파일들 조회 → 모두 삭제(하드 교체)
    List<UploadFile> old = listByUserSub(userSub);
    if (!old.isEmpty()) {
      // 건수가 적으므로 간단 루프 삭제(원하면 TransactWrite로 묶어도 됨)
      for (UploadFile f : old) {
        table.deleteItem(Key.builder()
            .partitionValue(f.getUserSub())
            .sortValue(f.getFileId())
            .build());
      }
    }

    // 2) 신규 파일 upsert
    long now = Instant.now().toEpochMilli();
    String ymd = LocalDate.now(ZoneOffset.UTC).toString(); // ex) 2025-10-22
    String fileType = "role-doc"; // 기본값(키 경로로 매핑 가능)

    for (String key : fileKeyList) {
      if (key == null || key.isBlank())
        throw new IllegalArgumentException("empty fileKey");

      // fileType 추론(필요 시 규칙 보강)
      String inferred = inferTypeFromKey(key);
      if (inferred != null) fileType = inferred;

      // 파일명에서 uuid 추출 시도
      String filename = key.substring(key.lastIndexOf('/') + 1); // "uuid.png"
      String nameNoExt = filename.replaceFirst("\\.[^.]+$", "");
      String uuid = UUID_RE.matcher(nameNoExt).matches()
          ? nameNoExt
          : UUID.randomUUID().toString();

      String fileId = fileType + "#" + ymd + "#" + uuid;

      UploadFile item = UploadFile.builder()
          .userSub(userSub)
          .fileId(fileId)            // SK
          .fileType(fileType)
          .bucket(ROLE_FILES_BUCKET)
          .key(key)
          .contentType(null)         // 필요 시 HeadObject나 presign 메타로 채우기
          .size(null)                // 필요 시 HeadObject나 presign 메타로 채우기
          .createdAt(now)
          .isDeleted(false)
          .deletedAt(null)
          .build();

      table.putItem(item);          // upsert
    }
  }

  /** userSub 파티션으로 전체 조회 */
  private List<UploadFile> listByUserSub(String userSub) {
    List<UploadFile> out = new ArrayList<>();
    PageIterable<UploadFile> pages = table.query(r -> r
        .queryConditional(QueryConditional.keyEqualTo(Key.builder()
            .partitionValue(userSub).build()))
        .consistentRead(false));
    for (Page<UploadFile> p : pages) out.addAll(p.items());
    return out;
  }

  /** key 경로에서 파일 타입을 간단 추론(필요 시 규칙 추가) */
  private static String inferTypeFromKey(String key) {
    if (key.contains("/roles/credentials/")) return "role-doc";
    return null;
  }
}
