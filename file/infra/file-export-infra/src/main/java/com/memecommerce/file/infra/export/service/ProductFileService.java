package com.memecommerce.file.infra.export.service;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.factory.FileFactory;
import com.memecommerce.file.infra.export.repository.FileDdbOutboundAdapterImplV1;
import com.memecommerce.file.infra.export.supoort.FileOutboxTargetUtils;
import com.memecommerce.file.infra.export.validator.ProductFileCommandValidator;
import com.memecommerce.file.infra.outbox.command.CreateFileCleanupOutboxCommand;
import com.memecommerce.file.infra.outbox.entity.FileOutboxTarget;
import com.memecommerce.file.infra.outbox.repository.FileOutboxRepositoryImplV1;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductCertificateFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductImageFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.DeleteOwnedProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.DeleteProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.product.ReplaceProductFilesCommand;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class ProductFileService {
  private static final int MAX_S3_CONCURRENCY = 4;

  private final ProductFileCommandValidator validator;
  private final Clock clock;
  private final FileFactory fileFactory;
  private final FileDdbOutboundAdapterImplV1 adapter;
  private final ObjectStoragePort objectStorage;
  private final String privateBucket;
  private final String publicBucket;
  private final FileOutboxRepositoryImplV1 outboxRepository;

  public EnqueueProductFileCleanupCommand createProductFilesWithCleanupHandle(
      CreateProductFilesCommand command) {
    long startedAt = System.nanoTime();
    validator.validateCreateProductFiles(command);

    final List<S3ObjectMeta> certificates = command.getCertificates();
    final List<S3ObjectMeta> images = command.getImages();
    final String userSub = command.getUserSub().trim();
    final String productId = command.getProductId().trim();
    final String ownerPubId = command.getOwnerPubId().trim();

    List<String> createdSkList = new ArrayList<>();
    List<S3ObjectMeta> registeredCertificates = List.of();
    List<S3ObjectMeta> registeredImages = List.of();

    if (certificates != null && !certificates.isEmpty()) {
      registeredCertificates =
          moveProductObjects(
              loadObjectMetas(certificates, privateBucket, ownerPubId, productId, false),
              privateBucket,
              ownerPubId,
              productId,
              command.getProductName(),
              false);
      List<StoredFileRef> certRefs =
          createProductCertificateFiles(
              CreateProductCertificateFilesCommand.of(
                  registeredCertificates,
                  privateBucket,
                  userSub,
                  FileConstant.PRODUCT_CERT,
                  ownerPubId));

      collectFileIds(certRefs, createdSkList);
    }

    if (images != null && !images.isEmpty()) {
      registeredImages =
          moveProductObjects(
              loadObjectMetas(images, publicBucket, ownerPubId, productId, true),
              publicBucket,
              ownerPubId,
              productId,
              command.getProductName(),
              true);
      List<StoredFileRef> imageRefs =
          createProductImageFiles(
              CreateProductImageFilesCommand.of(
                  registeredImages, publicBucket, userSub, ownerPubId));

      collectFileIds(imageRefs, createdSkList);
    }

    if (createdSkList.isEmpty()) {
      log.info(
          "product_file_registration elapsedMs={} productId={} files=0",
          elapsedMillis(startedAt),
          productId);
      return EnqueueProductFileCleanupCommand.of(userSub);
    }

    List<String> createdPkList = Collections.nCopies(createdSkList.size(), userSub);
    log.info(
        "product_file_registration elapsedMs={} productId={} files={}",
        elapsedMillis(startedAt),
        productId,
        createdSkList.size());
    return EnqueueProductFileCleanupCommand.of(
        userSub,
        createdPkList,
        createdSkList,
        keysOf(registeredImages),
        keysOf(registeredCertificates),
        remapCoverKey(command.getCoverImageKey(), images, registeredImages));
  }

  public EnqueueProductFileCleanupCommand replaceProductFilesWithCleanupHandle(
      ReplaceProductFilesCommand command) {
    validator.validateReplaceProductFiles(command);

    final List<S3ObjectMeta> certificates = command.getCertificates();
    final List<S3ObjectMeta> images = command.getImages();
    final String userSub = command.getUserSub().trim();
    final String nickname = command.getNickname().trim();

    List<String> createdSkList = new ArrayList<>();

    if (certificates != null) {
      deleteExistingProductFilesByType(userSub, FileConstant.PRODUCT_CERT);

      if (!certificates.isEmpty()) {
        List<StoredFileRef> newCertRefs =
            createProductCertificateFiles(
                CreateProductCertificateFilesCommand.of(
                    loadObjectMetas(certificates, privateBucket, userSub),
                    privateBucket,
                    userSub,
                    FileConstant.PRODUCT_CERT,
                    nickname));

        collectFileIds(newCertRefs, createdSkList);
      }
    }

    if (images != null) {
      deleteExistingProductFilesByType(userSub, FileConstant.PRODUCT_IMAGE);

      if (!images.isEmpty()) {
        List<StoredFileRef> newImageRefs =
            createProductImageFiles(
                CreateProductImageFilesCommand.of(
                    loadObjectMetas(images, publicBucket, userSub),
                    publicBucket,
                    userSub,
                    nickname));

        collectFileIds(newImageRefs, createdSkList);
      }
    }

    if (createdSkList.isEmpty()) {
      return EnqueueProductFileCleanupCommand.of(userSub);
    }

    List<String> createdPkList = Collections.nCopies(createdSkList.size(), userSub);
    return EnqueueProductFileCleanupCommand.of(userSub, createdPkList, createdSkList);
  }

  public List<StoredFileRef> createProductCertificateFiles(
      CreateProductCertificateFilesCommand command) {
    List<S3ObjectMeta> cleaned =
        validator.validateCreateProductCertificateFiles(command, privateBucket);

    return createProductFiles(
        cleaned,
        command.getUserSub().trim(),
        command.getPubId().trim(),
        FileConstant.PRODUCT_CERT,
        command.getPrivateBucket());
  }

  public List<StoredFileRef> createProductImageFiles(CreateProductImageFilesCommand command) {
    List<S3ObjectMeta> cleaned = validator.validateCreateProductImageFiles(command, publicBucket);

    return createProductFiles(
        cleaned,
        command.getUserSub().trim(),
        command.getPubId().trim(),
        FileConstant.PRODUCT_IMAGE,
        command.getPublicBucket());
  }

  public void deleteProductFiles(DeleteProductFilesCommand command) {
    validator.validateDeleteProductFiles(command);

    final String sub = command.getSub().trim();
    final List<String> pkList = command.getPkList();
    final List<String> skList = command.getSkList();

    List<String> productFileKeys =
        adapter.findAllByPkAndSk(pkList, skList).stream()
            .map(UploadFile::getKey)
            .filter(Objects::nonNull)
            .filter(key -> !key.isBlank())
            .distinct()
            .toList();

    if (!productFileKeys.isEmpty()) {
      objectStorage.deleteAllBatch(privateBucket, productFileKeys);
    }

    adapter.deleteAllByPkAndSk(pkList, skList);
  }

  public void enqueueProductFileCleanupOutbox(EnqueueProductFileCleanupCommand cleanupHandle) {
    if (cleanupHandle == null || cleanupHandle.isEmpty()) {
      return;
    }

    validator.validateEnqueueProductFileCleanup(cleanupHandle);

    List<FileOutboxTarget> targets =
        FileOutboxTargetUtils.toTargets(cleanupHandle.getPkList(), cleanupHandle.getSkList());

    if (targets.isEmpty()) {
      return;
    }

    outboxRepository.put(
        CreateFileCleanupOutboxCommand.of(cleanupHandle.getUserSub(), targets, Instant.now(clock)));
  }

  public void deleteOwnedProductFilesByKeys(DeleteOwnedProductFilesCommand command) {
    List<String> cleaned = validator.validateDeleteOwnedProductFiles(command);
    String sub = command.getSub().trim();

    List<UploadFile> files = adapter.findAllByUserAndKeys(sub, cleaned);
    if (files == null || files.isEmpty()) {
      return;
    }

    List<String> verifiedKeys =
        files.stream()
            .map(UploadFile::getKey)
            .filter(key -> key != null && !key.isBlank())
            .distinct()
            .toList();

    if (!verifiedKeys.isEmpty()) {
      objectStorage.deleteAllBatch(privateBucket, verifiedKeys);
    }

    List<String> fileIds =
        files.stream().map(UploadFile::getFileId).filter(Objects::nonNull).distinct().toList();

    if (!fileIds.isEmpty()) {
      adapter.deleteAll(sub, fileIds);
    }
  }

  private List<StoredFileRef> createProductFiles(
      List<S3ObjectMeta> cleaned, String userSub, String pubId, String fixedType,
      String productAssetBucket) {
    List<UploadFile> uploadFileList = toUploadFiles(userSub, pubId, fixedType, productAssetBucket, cleaned);

    adapter.putAll(uploadFileList);

    return fileFactory.fromStoredFileRefList(uploadFileList);
  }

  private void deleteExistingProductFilesByType(String userSub, String type) {
    List<UploadFile> oldFiles = adapter.listByUserAndType(userSub, type);

    List<String> oldKeys =
        oldFiles == null
            ? List.of()
            : oldFiles.stream()
                .map(UploadFile::getKey)
                .filter(key -> key != null && !key.isBlank())
                .distinct()
                .toList();

    if (!oldKeys.isEmpty()) {
      objectStorage.deleteAllBatch(privateBucket, oldKeys);
    }

    List<String> oldFileIds =
        oldFiles == null
            ? List.of()
            : oldFiles.stream()
                .map(UploadFile::getFileId)
                .filter(fileId -> fileId != null && !fileId.isBlank())
                .distinct()
                .toList();

    if (!oldFileIds.isEmpty()) {
      adapter.deleteAll(userSub, oldFileIds);
    }
  }

  private List<UploadFile> toUploadFiles(
      String userSub, String pubId, String type, String productAssetBucket, List<S3ObjectMeta> metas) {
    Instant now = Instant.now(clock);
    List<UploadFile> uploadFileList = new ArrayList<>(metas.size());

    for (S3ObjectMeta meta : metas) {
      String fileId = buildFileId(type, now, UUID.randomUUID());

      uploadFileList.add(
          fileFactory.fromWithPubId(
              userSub,
              fileId,
              meta.getKey(),
              pubId,
              productAssetBucket,
              null,
              meta.getContentType(),
              meta.getSize(),
              now));
    }

    return uploadFileList;
  }

  private List<S3ObjectMeta> loadObjectMetas(
      List<S3ObjectMeta> metas, String productAssetBucket, String ownerPubId, String productId,
      boolean image) {
    String temporaryPrefix =
        productAssetBucket.equals(publicBucket)
            ? "public/users/" + ownerPubId + "/products/"
            : "private/certs/users/" + ownerPubId + "/products/";
    String finalPrefix = finalKeyPrefix(ownerPubId, productId, image);
    List<String> keys =
        metas.stream()
            .filter(Objects::nonNull)
            .map(S3ObjectMeta::getKey)
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(key -> !key.isBlank())
            .toList();

    for (String key : keys) {
      if (!key.startsWith(temporaryPrefix) || key.startsWith(finalPrefix)) {
        if (!key.startsWith(finalPrefix)) {
          throw FileCustomException.invalidArgument(
              "product upload key does not belong to the requester");
        }
      }
    }
    return parallelMap(keys, key -> objectStorage.head(productAssetBucket, key));
  }

  private List<S3ObjectMeta> loadObjectMetas(
      List<S3ObjectMeta> metas, String productAssetBucket, String ownerPubId) {
    String keyPrefix =
        productAssetBucket.equals(publicBucket)
            ? "public/users/" + ownerPubId + "/products/"
            : "private/certs/users/" + ownerPubId + "/products/";
    List<String> keys =
        metas.stream()
            .filter(Objects::nonNull)
            .map(S3ObjectMeta::getKey)
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(key -> !key.isBlank())
            .toList();
    for (String key : keys) {
      if (!key.startsWith(keyPrefix)) {
        throw FileCustomException.invalidArgument(
            "product upload key does not belong to the requester");
      }
    }
    return parallelMap(keys, key -> objectStorage.head(productAssetBucket, key));
  }

  private List<S3ObjectMeta> moveProductObjects(
      List<S3ObjectMeta> metas,
      String productAssetBucket,
      String ownerPubId,
      String productId,
      String productName,
      boolean image) {
    List<S3ObjectMeta> moved = new ArrayList<>();
    List<MoveTarget> pendingMoves = new ArrayList<>();
    String ymPath = YearMonth.now(ZoneOffset.UTC).toString().replace('-', '/');
    String baseName = safeObjectBaseName(productName);
    for (int index = 0; index < metas.size(); index++) {
      S3ObjectMeta meta = metas.get(index);
      if (meta.getKey().startsWith(finalKeyPrefix(ownerPubId, productId, image))) {
        moved.add(meta);
        continue;
      }
      String filename = baseName + "_" + (index + 1) + extension(meta.getKey());
      String target =
          image
              ? "public/users/%s/products/%s/images/%s/%s"
                  .formatted(ownerPubId, productId, ymPath, filename)
              : "private/certs/users/%s/products/%s/%s/%s"
                  .formatted(ownerPubId, productId, ymPath, filename);
      pendingMoves.add(new MoveTarget(meta.getKey(), target));
      moved.add(
          S3ObjectMeta.builder()
              .key(target)
              .contentType(meta.getContentType())
              .size(meta.getSize())
              .build());
    }
    parallelMap(
        pendingMoves,
        move -> {
          objectStorage.copy(productAssetBucket, move.sourceKey(), move.targetKey());
          return move;
        });
    if (!pendingMoves.isEmpty()) {
      objectStorage.deleteAllBatch(
          productAssetBucket, pendingMoves.stream().map(MoveTarget::sourceKey).toList());
    }
    return moved;
  }

  private static String finalKeyPrefix(String ownerPubId, String productId, boolean image) {
    return image
        ? "public/users/%s/products/%s/images/".formatted(ownerPubId, productId)
        : "private/certs/users/%s/products/%s/".formatted(ownerPubId, productId);
  }

  private static <T, R> List<R> parallelMap(
      List<T> values, java.util.function.Function<T, R> action) {
    List<R> result = new ArrayList<>(values.size());
    for (int start = 0; start < values.size(); start += MAX_S3_CONCURRENCY) {
      int end = Math.min(start + MAX_S3_CONCURRENCY, values.size());
      List<CompletableFuture<R>> futures =
          values.subList(start, end).stream()
              .map(value -> CompletableFuture.supplyAsync(() -> action.apply(value)))
              .toList();
      for (CompletableFuture<R> future : futures) {
        try {
          result.add(future.join());
        } catch (CompletionException exception) {
          throw FileCustomException.invalidArgument(
              "S3 product file operation failed", exception.getCause());
        }
      }
    }
    return result;
  }

  private static long elapsedMillis(long startedAt) {
    return (System.nanoTime() - startedAt) / 1_000_000;
  }

  private record MoveTarget(String sourceKey, String targetKey) {}

  private static List<String> keysOf(List<S3ObjectMeta> metas) {
    return metas.stream().map(S3ObjectMeta::getKey).toList();
  }

  private static String remapCoverKey(
      String sourceCoverKey, List<S3ObjectMeta> source, List<S3ObjectMeta> moved) {
    if (sourceCoverKey == null) return null;
    for (int i = 0; i < source.size() && i < moved.size(); i++) {
      if (sourceCoverKey.equals(source.get(i).getKey())) return moved.get(i).getKey();
    }
    return sourceCoverKey;
  }

  private static String safeObjectBaseName(String productName) {
    String value = productName == null ? "" : productName.trim();
    value = value.replaceAll("[\\\\/:*?\"<>|]", "").replaceAll("\\s+", "_");
    return value.isBlank() ? "product" : value;
  }

  private static String extension(String key) {
    int dot = key == null ? -1 : key.lastIndexOf('.');
    return dot < 0 ? "" : key.substring(dot);
  }

  private static void collectFileIds(List<StoredFileRef> refs, List<String> target) {
    if (refs == null || refs.isEmpty()) {
      return;
    }

    for (StoredFileRef ref : refs) {
      if (ref != null && ref.getFileId() != null && !ref.getFileId().isBlank()) {
        target.add(ref.getFileId());
      }
    }
  }

  private static String buildFileId(String type, Instant ts, UUID uuid) {
    return type + "#" + DateTimeFormatter.ISO_INSTANT.format(ts) + "#" + uuid;
  }
}
