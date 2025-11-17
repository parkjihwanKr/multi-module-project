package com.memecommerce.file.domain.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.FileMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.converter.FileConverter;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.repository.FileRepositoryV1;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileServiceImplV1 implements FileServiceV1 {

  private final FileRepositoryV1 fileRepository;
  private final ObjectStoragePort objectStorage;
  private final String bucket;

  @Override
  public void replaceRoleProof(
      String sub, List<String> fileKeyList, String ownerNickname) {
    if (sub == null || sub.isBlank())
      throw new IllegalArgumentException("sub is required");
    if (fileKeyList == null || fileKeyList.isEmpty())
      throw new IllegalArgumentException("1~3 fileKeys required");
    if (fileKeyList.size() > 3)
      throw new IllegalArgumentException("fileKey is greater than 3");

    var cleaned
        = fileKeyList.stream().filter(k -> k != null && !k.isBlank())
        .map(String::trim).distinct().toList();
    if (cleaned.isEmpty())
      throw new IllegalArgumentException("empty fileKeys");

    List<UploadFile> oldFileList = fileRepository.listByUserAndType(sub, "role-doc");
    List<String> oldKeys = oldFileList.stream()
        .map(UploadFile::getKey)
        .filter(k -> k != null && !k.isBlank())
        .toList();
    List<String> oldIds  = oldFileList.stream()
        .map(UploadFile::getFileId)
        .toList();

    // 2) S3 삭제 (보수적 전략: 실패 시 예외 던져 중단)
    if (!oldKeys.isEmpty()) objectStorage.deleteAll(bucket, oldKeys);

    // 3) DDB 삭제
    if (!oldIds.isEmpty()) fileRepository.deleteAll(sub, oldIds);

    // 4) 신규 메타 저장
    var now = Instant.now();
    var nowEpochMillis = now.toEpochMilli();
    List<UploadFile> newItems = new ArrayList<UploadFile>(cleaned.size());
    for (String key : cleaned) {
      String fileId = buildFileId("role-doc", now, UUID.randomUUID());
      newItems.add(
          FileConverter.toEntity(sub, fileId, key, nowEpochMillis, ownerNickname));
    }
    fileRepository.putAll(newItems);
  }

  @Override
  public List<StoredFileRef> createProductCert(
      List<FileMeta> fileMetaList, String userSub, String type, String ownerNickname) {

    final String TYPE_CERT = "product-certificates";
    if (!TYPE_CERT.equals(type))
      throw new IllegalArgumentException("상품 증명(type=" + type + ")만 업로드 가능합니다.");

    // PDF만 허용, 10MB 제한
    return createProductFiles(
        fileMetaList, userSub, ownerNickname,
        TYPE_CERT,
        10L * 1024 * 1024,
        ct -> ct != null && ct.equalsIgnoreCase("application/pdf"));
  }

  @Override
  public List<StoredFileRef> createProductImage(
      List<FileMeta> fileMetaList, String userSub, String ownerNickname) {

    final String TYPE_IMG = "product-images";

    // 이미지 MIME만 허용, 5MB 제한
    return createProductFiles(
        fileMetaList, userSub, ownerNickname,
        TYPE_IMG,
        5L * 1024 * 1024,
        FileExts::isAllowedImageMime);
  }

  @Override
  public void deleteProductFiles(
      String sub, List<String> pkList, List<String> skList) {
    if (sub == null || sub.isBlank())
      throw new IllegalArgumentException("sub is required");
    if(pkList.size() != skList.size())
      throw new IllegalArgumentException("요청하신 pk, sk의 개수가 맞지 않습니다.");
    if(pkList.isEmpty() || skList.isEmpty())
      throw new IllegalArgumentException("요청하신 pk, sk가 없습니다");

    List<String> productFilesKeyList
        = fileRepository.findAllByPkAndSk(pkList, skList).stream()
        .map(UploadFile::getKey)
        .toList();

    objectStorage.deleteAllBatch(bucket, productFilesKeyList);
    fileRepository.deleteAllByPkAndPk(pkList, skList);
  }

  /** 타입/용량/MIME 정책을 주입받아 공통 업로드 처리 */
  private List<StoredFileRef> createProductFiles(
      List<FileMeta> fileMetaList,
      String userSub,
      String ownerNickname,
      String fixedType,
      long maxBytes,
      Predicate<String> mimeAllowed) {

    // 0) 공통 입력 검증
    if (userSub == null || userSub.isBlank())
      throw new IllegalArgumentException("userSub is required");
    if (fileMetaList == null || fileMetaList.isEmpty())
      throw new IllegalArgumentException("at least 1 file is required");

    // 1) 정규화 + 기본 필터
    var cleaned = normalizeAndFilter(fileMetaList);
    if (cleaned.isEmpty())
      throw new IllegalArgumentException("empty file list");

    // 2) 정책 검증 (용량/MIME)
    validatePolicy(cleaned, maxBytes, mimeAllowed);

    // 3) 엔티티 변환 + 저장 + 반환
    var uploadFileList = toUploadFiles(userSub, ownerNickname, fixedType, cleaned);
    fileRepository.putAll(uploadFileList);
    return FileConverter.toStoredFileRefList(uploadFileList);
  }

  /** key/contentType trim, null 제거, 중복 제거 */
  private static List<FileMeta> normalizeAndFilter(List<FileMeta> fileMetaList) {
    return fileMetaList.stream()
        .filter(Objects::nonNull)
        .map(m -> new FileMeta(
            m.getKey() == null ? null : m.getKey().trim(),
            m.getContentType() == null ? null : m.getContentType().trim(),
            m.getSize()))
        .filter(m -> m.getKey() != null && !m.getKey().isBlank())
        .distinct()
        .toList();
  }

  /** 사이즈/허용 MIME 검증 */
  private static void validatePolicy(
      List<FileMeta> metas,
      long maxBytes,
      java.util.function.Predicate<String> mimeAllowed) {

    for (var fm : metas) {
      if (fm.getSize() == null || fm.getSize() < 0 || fm.getSize() > maxBytes)
        throw new IllegalArgumentException("invalid size: " + fm.getSize());
      if (!mimeAllowed.test(fm.getContentType()))
        throw new IllegalArgumentException("unsupported mime: " + fm.getContentType());
    }
  }

  /** UploadFile 리스트로 변환 */
  private static List<UploadFile> toUploadFiles(
      String userSub,
      String ownerNickname,
      String type,
      List<FileMeta> metas) {

    var now = Instant.now();
    var nowMs = now.toEpochMilli();
    List<UploadFile> list = new ArrayList<>(metas.size());
    for (var fm : metas) {
      String fileId = buildFileId(type, now, UUID.randomUUID());
      list.add(FileConverter.toEntity(
          userSub, fileId, fm.getKey(), nowMs, ownerNickname,
          fm.getContentType(), fm.getSize()));
    }
    return list;
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    // UTC 고정폭 포맷(사전식 정렬 안전) — ISO_INSTANT 또는 epoch_ms 사용
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
