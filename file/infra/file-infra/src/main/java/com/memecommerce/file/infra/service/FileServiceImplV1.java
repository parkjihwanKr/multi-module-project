package com.memecommerce.file.infra.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import com.memecommerce.file.port.service.FileServiceV1;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileServiceImplV1 implements FileServiceV1 {
  private final Clock clock;
  private static final String TYPE_PRODUCT_IMAGE = FileConstant.PRODUCT_IMAGE;
  private static final String TYPE_PRODUCT_CERT = FileConstant.PRODUCT_CERT;

  private final FileFactory fileFactory;
  private final FileRepositoryV1 fileRepository;
  private final ObjectStoragePort objectStorage;
  private final String bucket;

  private final FileCleanupOutboxRepositoryV1 fileCleanupOutboxRepository;

  @Override
  public void replaceRoleProof(
      String sub, List<String> fileKeyList, String ownerNickname) {

    // 0) 입력 검증
    FileAssert.requireNonBlank("sub", sub);
    FileAssert.requireNonNull("fileKeyList", fileKeyList);
    FileAssert.require(!fileKeyList.isEmpty(), "1~3 fileKeys는 필수 입력란입니다.");
    FileAssert.require(fileKeyList.size() <= 3, "fileKey는 3개보다 크면 안됩니다.");

    var cleaned = fileKeyList.stream()
        .filter(k -> k != null && !k.isBlank())
        .map(String::trim)
        .distinct()
        .toList();
    FileAssert.require(!cleaned.isEmpty(), "fileKeys가 비어있습니다.");

    // 1) 기존 메타 조회
    List<UploadFile> oldFileList = fileRepository.listByUserAndType(sub, "role-doc");
    List<String> oldKeys = oldFileList.stream()
        .map(UploadFile::getKey)
        .filter(k -> k != null && !k.isBlank())
        .toList();
    List<String> oldIds = oldFileList.stream()
        .map(UploadFile::getFileId)
        .toList();

    // 2) S3 삭제 (보수적 전략: 실패 시 예외 던져 중단)
    if (!oldKeys.isEmpty()) objectStorage.deleteAll(bucket, oldKeys);

    // 3) DDB 삭제
    if (!oldIds.isEmpty()) fileRepository.deleteAll(sub, oldIds);

    // 4) 신규 메타 저장
    Instant now = Instant.now(clock);
    // var nowEpochMillis = now.toEpochMilli();
    List<UploadFile> newItems = new ArrayList<>(cleaned.size());
    for (String key : cleaned) {
      String fileId = buildFileId("role-doc", now, UUID.randomUUID());
      newItems.add(
          fileFactory.from(sub, fileId, key, ownerNickname, now));
    }
    fileRepository.putAll(newItems);
  }

  @Override
  public EnqueueProductFileCleanupCommand createProductTask(
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images, String userSub, String nickname){
    // 결과로 생성된 파일들의 fileId(SK) 수집
    List<String> skList = new ArrayList<>();

    // 1) certificates 처리
    if (certificates != null && !certificates.isEmpty()) {
      // 기존 createProductCert가 type 검증을 하고 있으니 그대로 재사용
      List<StoredFileRef> certRefs = createProductCert(
          certificates, userSub, TYPE_PRODUCT_CERT, nickname);

      for (StoredFileRef ref : certRefs) {
        if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
          skList.add(ref.getFileId());
        }
      }
    }

    // 2) images 처리
    if (images != null && !images.isEmpty()) {
      List<StoredFileRef> imgRefs = createProductImage(images, userSub, nickname);

      for (StoredFileRef ref : imgRefs) {
        if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
          skList.add(ref.getFileId());
        }
      }
    }

    if (skList.isEmpty())
      return EnqueueProductFileCleanupCommand.of(userSub);

    List<String> pkList = Collections.nCopies(skList.size(), userSub);
    return EnqueueProductFileCleanupCommand.of(userSub, pkList, skList);
  }

  @Override
  public List<StoredFileRef> createProductCert(
      List<S3ObjectMeta> fileMetaList, String userSub, String type, String ownerNickname) {

    FileAssert.require(
        FileConstant.PRODUCT_CERT.equals(type),
        "상품 증명(type=" + type + ")만 업로드 가능합니다.");

    // PDF만 허용, 10MB 제한
    return createProductFiles(
        fileMetaList, userSub, ownerNickname, FileConstant.PRODUCT_CERT, 10L * 1024 * 1024,
        ct -> ct != null && ct.equalsIgnoreCase("application/pdf"));
  }

  @Override
  public List<StoredFileRef> createProductImage(
      List<S3ObjectMeta> fileMetaList, String userSub, String ownerNickname) {

    // 이미지 MIME만 허용, 5MB 제한
    return createProductFiles(
        fileMetaList, userSub, ownerNickname, TYPE_PRODUCT_IMAGE,
        5L * 1024 * 1024, FileExts::isAllowedImageMime);
  }

  @Override
  public void deleteProductFiles(
      String sub, List<String> pkList, List<String> skList) {

    FileAssert.requireNonBlank("sub", sub);
    FileAssert.require(
        pkList.size() == skList.size(),
        "요청하신 pk, sk의 개수가 맞지 않습니다.");
    FileAssert.require(
        !pkList.isEmpty() && !skList.isEmpty(),
        "요청하신 pk, sk가 없습니다");

    List<String> productFilesKeyList =
        fileRepository.findAllByPkAndSk(pkList, skList).stream()
            .map(UploadFile::getKey)
            .toList();

    objectStorage.deleteAllBatch(bucket, productFilesKeyList);
    fileRepository.deleteAllByPkAndSk(pkList, skList);
  }

  /** 타입/용량/MIME 정책을 주입받아 공통 업로드 처리 */
  private List<StoredFileRef> createProductFiles(
      List<S3ObjectMeta> fileMetaList, String userSub, String ownerNickname,
      String fixedType, long maxBytes, Predicate<String> mimeAllowed) {

    // 0) 공통 입력 검증
    FileAssert.requireNonBlank("userSub", userSub);
    FileAssert.requireNonNull("fileMetaList", fileMetaList);
    FileAssert.require(!fileMetaList.isEmpty(), "적어도 하나의 파일은 필요합니다.");

    // 1) 정규화 + 기본 필터
    var cleaned = normalizeAndFilter(fileMetaList);
    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어있습니다.");

    // 2) 정책 검증 (용량/MIME)
    validatePolicy(cleaned, maxBytes, mimeAllowed);

    // 3) 엔티티 변환 + 저장 + 반환
    var uploadFileList = toUploadFiles(userSub, ownerNickname, fixedType, cleaned);
    fileRepository.putAll(uploadFileList);
    return fileFactory.fromStoredFileRefList(uploadFileList);
  }

  /** key/contentType trim, null 제거, 중복 제거 */
  private static List<S3ObjectMeta> normalizeAndFilter(List<S3ObjectMeta> fileMetaList) {
    return fileMetaList.stream()
        .filter(Objects::nonNull)
        .map(m -> new S3ObjectMeta(
            m.getKey() == null ? null : m.getKey().trim(),
            m.getContentType() == null ? null : m.getContentType().trim(),
            m.getSize()))
        .filter(m -> m.getKey() != null && !m.getKey().isBlank())
        .distinct()
        .toList();
  }

  /** 사이즈/허용 MIME 검증 */
  private static void validatePolicy(
      List<S3ObjectMeta> metas, long maxBytes, Predicate<String> mimeAllowed) {

    for (var fm : metas) {
      FileAssert.require(
          fm.getSize() != null && fm.getSize() >= 0 && fm.getSize() <= maxBytes,
          "invalid size: " + fm.getSize());

      FileAssert.require(
          mimeAllowed.test(fm.getContentType()),
          "지원하지 않는 mime type : " + fm.getContentType());
    }
  }

  /** UploadFile 리스트로 변환 */
  private List<UploadFile> toUploadFiles(
      String userSub,String ownerNickname, String type, List<S3ObjectMeta> metas) {

    var now = Instant.now(clock);
    // var nowMs = now.toEpochMilli();
    List<UploadFile> list = new ArrayList<>(metas.size());
    for (var fm : metas) {
      String fileId = buildFileId(type, now, UUID.randomUUID());
      list.add(
          fileFactory.from(
              userSub, fileId, fm.getKey(), ownerNickname,
              fm.getContentType(), fm.getSize(), now));
    }
    return list;
  }

  @Override
  public void enqueueCleanupForProductCreateFailed(
      EnqueueProductFileCleanupCommand cleanupHandle){
//    fileCleanupOutboxRepository.put(
//        FileOutbox.pendingProductCreateFailed(
//            cleanupHandle.getUserSub(), cleanupHandle.getPkList(),
//            cleanupHandle.getSkList(), Instant.now()));
  }

  @Override
  public void deleteProductFilesByKeys(String sub, List<String> keyList) {
    // 0) 입력 검증/정규화
    FileAssert.requireNonBlank("sub", sub);
    FileAssert.requireNonNull("keyList", keyList);
    FileAssert.require(!keyList.isEmpty(), "삭제할 keyList가 비어있습니다.");

    var cleaned = keyList.stream()
        .filter(k -> k != null && !k.isBlank())
        .map(String::trim)
        .distinct()
        .toList();
    FileAssert.require(!cleaned.isEmpty(), "삭제할 keyList가 비어있습니다.");

    // 1) sub + keyList로 UploadFile 메타 조회 (소유권 검증의 핵심)
    List<UploadFile> files = fileRepository.findAllByUserAndKeys(sub, cleaned);
    if (files == null || files.isEmpty()) {
      // 소유권 확인된 메타가 없으면, S3도 지우지 않는다(안전)
      return;
    }

    // 2) "검증된 key"만 S3 삭제
    List<String> verifiedKeys = files.stream()
        .map(UploadFile::getKey)
        .filter(k -> k != null && !k.isBlank())
        .distinct()
        .toList();

    if (!verifiedKeys.isEmpty()) {
      objectStorage.deleteAllBatch(bucket, verifiedKeys);
    }

    // 3) DDB 메타 삭제는 "존재하는 메타"만(fileId 기준)
    List<String> fileIds = files.stream()
        .map(UploadFile::getFileId)
        .filter(Objects::nonNull)
        .distinct()
        .toList();

    if (!fileIds.isEmpty()) {
      fileRepository.deleteAll(sub, fileIds);
    }
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    // UTC 고정폭 포맷(사전식 정렬 안전) — ISO_INSTANT 또는 epoch_ms 사용
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
