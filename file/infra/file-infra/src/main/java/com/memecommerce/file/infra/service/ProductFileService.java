package com.memecommerce.file.infra.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.common.utils.FileExts;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.domain.support.FileAssert;
import com.memecommerce.file.infra.constants.ProductFileConstants;
import com.memecommerce.file.port.repository.FileCleanupOutboxRepositoryV1;
import com.memecommerce.file.port.repository.FileQueryRepositoryV1;
import com.memecommerce.file.port.repository.FileTxnRepositoryV1;
import com.memecommerce.file.port.usecase.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.port.usecase.command.product.CreateProductCertificateFilesCommand;
import com.memecommerce.file.port.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.CreateProductImageFilesCommand;
import com.memecommerce.file.port.usecase.command.product.DeleteOwnedProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.DeleteProductFilesCommand;
import com.memecommerce.file.port.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.usecase.command.product.ReplaceProductFilesCommand;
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
public class ProductFileService {

  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileQueryRepositoryV1 fileQueryRepository;
  private final FileTxnRepositoryV1 fileTxnRepository;
  private final ObjectStoragePort objectStorage;
  private final String privateBucket;
  private final FileCleanupOutboxRepositoryV1 fileCleanupOutboxRepository;

  public EnqueueProductFileCleanupCommand createProductFilesWithCleanupHandle(
      CreateProductFilesCommand command) {
    final List<S3ObjectMeta> certificates = command.getCertificates();
    final List<S3ObjectMeta> images = command.getImages();
    final String userSub = command.getUserSub();
    final String nickname = command.getNickname();

    // 1) 생성된 Product 파일의 fileId를 수집
    List<String> createdSkList = new ArrayList<>();

    // 2) 상품 증명 파일을 private bucket 기준으로 생성
    if (certificates != null && !certificates.isEmpty()) {
      List<StoredFileRef> certRefs =
          createProductCertificateFiles(
              CreateProductCertificateFilesCommand.of(
                  certificates, privateBucket, userSub, FileConstant.PRODUCT_CERT, nickname));

      for (StoredFileRef ref : certRefs) {
        if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
          createdSkList.add(ref.getFileId());
        }
      }
    }

    // 3) 상품 이미지 파일을 private bucket 기준으로 생성
    if (images != null && !images.isEmpty()) {
      List<StoredFileRef> imageRefs =
          createProductImageFiles(
              CreateProductImageFilesCommand.of(images, privateBucket, userSub, nickname));

      for (StoredFileRef ref : imageRefs) {
        if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
          createdSkList.add(ref.getFileId());
        }
      }
    }

    // 4) 생성된 파일이 없으면 빈 cleanup handle을 반환
    if (createdSkList.isEmpty()) return EnqueueProductFileCleanupCommand.of(userSub);

    // 5) cleanup outbox 적재용 pk, sk를 구성해서 반환
    List<String> createdPkList = Collections.nCopies(createdSkList.size(), userSub);
    return EnqueueProductFileCleanupCommand.of(userSub, createdPkList, createdSkList);
  }

  public EnqueueProductFileCleanupCommand replaceProductFilesWithCleanupHandle(
      ReplaceProductFilesCommand command) {
    final List<S3ObjectMeta> certificates = command.getCertificates();
    final List<S3ObjectMeta> images = command.getImages();
    final String userSub = command.getUserSub();
    final String nickname = command.getNickname();

    // 1) 교체 과정에서 새로 생성된 Product 파일의 fileId를 수집
    List<String> createdSkList = new ArrayList<>();

    // 2) 상품 증명 파일을 조회하고 기존 private 원본을 교체
    if (certificates != null) {
      List<UploadFile> oldCerts =
          fileQueryRepository.listByUserAndType(userSub, FileConstant.PRODUCT_CERT);

      List<String> oldCertKeys =
          oldCerts == null
              ? List.of()
              : oldCerts.stream()
                  .map(UploadFile::getKey)
                  .filter(key -> key != null && !key.isBlank())
                  .distinct()
                  .toList();

      if (!oldCertKeys.isEmpty()) objectStorage.deleteAllBatch(privateBucket, oldCertKeys);

      List<String> oldCertFileIds =
          oldCerts == null
              ? List.of()
              : oldCerts.stream()
                  .map(UploadFile::getFileId)
                  .filter(fileId -> fileId != null && !fileId.isBlank())
                  .distinct()
                  .toList();

      if (!oldCertFileIds.isEmpty()) fileTxnRepository.deleteAll(userSub, oldCertFileIds);

      if (!certificates.isEmpty()) {
        List<StoredFileRef> newCertRefs =
            createProductCertificateFiles(
                CreateProductCertificateFilesCommand.of(
                    certificates, privateBucket, userSub, FileConstant.PRODUCT_CERT, nickname));

        for (StoredFileRef ref : newCertRefs) {
          if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
            createdSkList.add(ref.getFileId());
          }
        }
      }
    }

    // 3) 상품 이미지 파일을 조회하고 기존 private 원본을 교체
    if (images != null) {
      List<UploadFile> oldImages =
          fileQueryRepository.listByUserAndType(userSub, FileConstant.PRODUCT_IMAGE);

      List<String> oldImageKeys =
          oldImages == null
              ? List.of()
              : oldImages.stream()
                  .map(UploadFile::getKey)
                  .filter(key -> key != null && !key.isBlank())
                  .distinct()
                  .toList();

      if (!oldImageKeys.isEmpty()) objectStorage.deleteAllBatch(privateBucket, oldImageKeys);

      List<String> oldImageFileIds =
          oldImages == null
              ? List.of()
              : oldImages.stream()
                  .map(UploadFile::getFileId)
                  .filter(fileId -> fileId != null && !fileId.isBlank())
                  .distinct()
                  .toList();

      if (!oldImageFileIds.isEmpty()) fileTxnRepository.deleteAll(userSub, oldImageFileIds);

      if (!images.isEmpty()) {
        List<StoredFileRef> newImageRefs =
            createProductImageFiles(
                CreateProductImageFilesCommand.of(images, privateBucket, userSub, nickname));

        for (StoredFileRef ref : newImageRefs) {
          if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
            createdSkList.add(ref.getFileId());
          }
        }
      }
    }

    // 4) 새로 생성된 파일이 없으면 빈 cleanup handle을 반환
    if (createdSkList.isEmpty()) {
      return EnqueueProductFileCleanupCommand.of(userSub);
    }

    // 5) cleanup outbox 적재용 pk, sk를 구성해서 반환
    List<String> createdPkList = Collections.nCopies(createdSkList.size(), userSub);
    return EnqueueProductFileCleanupCommand.of(userSub, createdPkList, createdSkList);
  }

  public List<StoredFileRef> createProductCertificateFiles(
      CreateProductCertificateFilesCommand command) {
    final List<S3ObjectMeta> fileMetaList = command.getFileMetaList();
    final String userSub = command.getUserSub();
    final String type = command.getType();
    final String pubId = command.getPubId();

    // 1) 상품 증명 타입인지 검증
    FileAssert.require(
        ProductFileConstants.PRODUCT_CERT_TYPE.equals(type),
        "상품 증명(type=" + type + ")만 업로드 가능합니다.");

    // 2) PDF 정책으로 상품 증명 파일을 생성
    return createProductFiles(
        fileMetaList,
        userSub,
        pubId,
        ProductFileConstants.PRODUCT_CERT_TYPE,
        ProductFileConstants.MAX_PRODUCT_CERT_BYTES,
        contentType ->
            contentType != null && contentType.equalsIgnoreCase(ProductFileConstants.PDF_MIME));
  }

  public List<StoredFileRef> createProductImageFiles(
      CreateProductImageFilesCommand command) {
    final List<S3ObjectMeta> fileMetaList = command.getFileMetaList();
    final String userSub = command.getUserSub();
    final String pubId = command.getPubId();

    // 1) 이미지 정책으로 상품 이미지 파일을 생성
    return createProductFiles(
        fileMetaList,
        userSub,
        pubId,
        FileConstant.PRODUCT_IMAGE,
        ProductFileConstants.MAX_IMAGE_BYTES,
        FileExts::isAllowedImageMime);
  }

  public void deleteProductFiles(DeleteProductFilesCommand command) {
    final String sub = command.getSub();
    final List<String> pkList = command.getPkList();
    final List<String> skList = command.getSkList();

    // 1) 삭제 요청에 필요한 입력값을 검증
    FileAssert.requireNonBlank("sub", sub);
    FileAssert.require(pkList.size() == skList.size(), "요청하신 pk, sk의 개수가 맞지 않습니다.");
    FileAssert.require(!pkList.isEmpty() && !skList.isEmpty(), "요청하신 pk, sk가 없습니다");

    // 2) 삭제 대상 Product 파일 key를 조회
    List<String> productFileKeys =
        fileQueryRepository.findAllByPkAndSk(pkList, skList).stream()
            .map(UploadFile::getKey)
            .filter(Objects::nonNull)
            .filter(key -> !key.isBlank())
            .distinct()
            .toList();

    // 3) private bucket의 원본 파일을 삭제
    if (!productFileKeys.isEmpty()) {
      objectStorage.deleteAllBatch(privateBucket, productFileKeys);
    }

    // 4) 파일 메타를 삭제
    fileTxnRepository.deleteAllByPkAndSk(pkList, skList);
  }

  public void enqueueProductFileCleanupOutbox(
      EnqueueProductFileCleanupCommand cleanupHandle) {

    // 1) Product 파일 cleanup outbox를 적재
    fileCleanupOutboxRepository.put(
        CreateFileCleanupOutboxCommand.of(
            cleanupHandle.getUserSub(),
            cleanupHandle.getPkList(),
            cleanupHandle.getSkList(),
            Instant.now(clock)));
  }

  public void deleteOwnedProductFilesByKeys(DeleteOwnedProductFilesCommand command) {
    final String sub = command.getSub();
    final List<String> keyList = command.getKeyList();

    // 1) 삭제할 key 목록을 정규화
    List<String> cleaned =
        keyList.stream()
            .filter(key -> key != null && !key.isBlank())
            .map(String::trim)
            .distinct()
            .toList();

    FileAssert.require(!cleaned.isEmpty(), "삭제할 keyList가 비어있습니다.");

    // 2) 소유권이 검증 가능한 Product 파일 메타를 조회
    List<UploadFile> files = fileQueryRepository.findAllByUserAndKeys(sub, cleaned);
    if (files == null || files.isEmpty()) {
      return;
    }

    // 3) 검증된 private 원본 key만 삭제
    List<String> verifiedKeys =
        files.stream()
            .map(UploadFile::getKey)
            .filter(key -> key != null && !key.isBlank())
            .distinct()
            .toList();

    if (!verifiedKeys.isEmpty()) {
      objectStorage.deleteAllBatch(privateBucket, verifiedKeys);
    }

    // 4) 검증된 파일 메타를 삭제
    List<String> fileIds =
        files.stream()
            .map(UploadFile::getFileId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();

    if (!fileIds.isEmpty()) {
      fileTxnRepository.deleteAll(sub, fileIds);
    }
  }

  private List<StoredFileRef> createProductFiles(
      List<S3ObjectMeta> fileMetaList,
      String userSub,
      String pub,
      String fixedType,
      long maxBytes,
      Predicate<String> mimeAllowed) {

    // 1) Product 파일 생성에 필요한 입력값을 검증
    FileAssert.requireNonBlank("userSub", userSub);
    FileAssert.requireNonNull("fileMetaList", fileMetaList);
    FileAssert.require(!fileMetaList.isEmpty(), "적어도 하나의 파일은 필요합니다.");

    // 2) 요청 파일 메타를 정규화
    List<S3ObjectMeta> cleaned = normalizeAndFilter(fileMetaList);
    FileAssert.require(!cleaned.isEmpty(), "파일 리스트가 비어있습니다.");

    // 3) 파일 크기와 mime 정책을 검증
    validatePolicy(cleaned, maxBytes, mimeAllowed);

    // 4) UploadFile 메타를 생성하고 저장
    List<UploadFile> uploadFileList = toUploadFiles(userSub, pub, fixedType, cleaned);
    fileTxnRepository.putAll(uploadFileList);

    // 5) 저장된 파일 메타를 반환 객체로 변환
    return fileFactory.fromStoredFileRefList(uploadFileList);
  }

  private static List<S3ObjectMeta> normalizeAndFilter(List<S3ObjectMeta> fileMetaList) {
    // 1) null 제거와 trim 처리를 통해 파일 메타를 정규화
    return fileMetaList.stream()
        .filter(Objects::nonNull)
        .map(
            meta ->
                new S3ObjectMeta(
                    trimToNull(meta.getKey()), trimToNull(meta.getContentType()), meta.getSize()))
        .filter(meta -> meta.getKey() != null && !meta.getKey().isBlank())
        .distinct()
        .toList();
  }

  private static void validatePolicy(
      List<S3ObjectMeta> metas, long maxBytes, Predicate<String> mimeAllowed) {

    // 1) 파일별 크기와 mime 정책을 검증
    for (S3ObjectMeta meta : metas) {
      FileAssert.require(
          meta.getSize() != null && meta.getSize() >= 0 && meta.getSize() <= maxBytes,
          "invalid size: " + meta.getSize());

      FileAssert.require(
          mimeAllowed.test(meta.getContentType()),
          "지원하지 않는 mime type : " + meta.getContentType());
    }
  }

  private List<UploadFile> toUploadFiles(
      String userSub, String pub, String type, List<S3ObjectMeta> metas) {

    // 1) Product 파일 메타를 UploadFile로 변환 - 최초 생성은 무조건 privateBucket
    Instant now = Instant.now(clock);
    List<UploadFile> uploadFileList = new ArrayList<>(metas.size());

    for (S3ObjectMeta meta : metas) {
      String fileId = buildFileId(type, now, UUID.randomUUID());

      uploadFileList.add(
          fileFactory.fromWithPubId(
              userSub,
              fileId,
              meta.getKey(),
              pub,
              privateBucket,
              null,
              meta.getContentType(),
              meta.getSize(),
              now));
    }

    // 2) 생성된 UploadFile 목록을 반환
    return uploadFileList;
  }

  private static String trimToNull(String value) {
    // 1) 문자열을 trim 기준으로 정규화
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    // 1) type, timestamp, uuid 기준으로 fileId를 생성
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
