package com.memecommerce.file.infra.export.service;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.file.port.export.usecase.command.EnqueueFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.CreateEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.DeleteEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.EmojiFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.emoji.PatchEmojiFileCommand;
import com.memecommerce.file.port.export.usecase.command.memeemoji.CreateMemeEmojiImageCommand;
import com.memecommerce.file.port.export.usecase.command.memeemoji.DeleteMemeEmojiImageCommand;
import com.memecommerce.file.port.export.usecase.command.memeemoji.PatchMemeEmojiImageCommand;
import com.memecommerce.file.port.export.usecase.command.post.CreatePostImageFilesCommand;
import com.memecommerce.file.port.export.usecase.command.post.ReplacePostImageFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductCertificateFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.CreateProductImageFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.DeleteOwnedProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.DeleteProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.product.EnqueueProductFileCleanupCommand;
import com.memecommerce.file.port.export.usecase.command.product.ReplaceProductFilesCommand;
import com.memecommerce.file.port.export.usecase.command.user.PatchRoleProofFilesOwnerNicknameCommand;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceRoleProofFilesCommand;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceUserFileCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboundPortImplV1 implements FileOutboundPortV1 {

  private final ProductFileService productFileService;
  private final EmojiFileService emojiFileService;
  private final MemeEmojiFileService memeEmojiFileService;
  private final RoleProofFileService roleProofFileService;
  private final UserProfileFileService userProfileFileService;
  private final PostFileService postFileService;

  @Override
  public List<FileSnapshot> replaceRoleProofFiles(ReplaceRoleProofFilesCommand command) {
    // 1) role proof 파일 교체를 전용 서비스에 위임
    return roleProofFileService.replaceRoleProofFiles(command);
  }

  @Override
  public void patchRoleProofFilesOwnerNickname(PatchRoleProofFilesOwnerNicknameCommand command) {
    roleProofFileService.patchOwnerNickname(command);
  }

  @Override
  public EnqueueProductFileCleanupCommand createProductFilesWithCleanupHandle(
      CreateProductFilesCommand command) {
    // 1) product 파일 생성 처리를 전용 서비스에 위임
    return productFileService.createProductFilesWithCleanupHandle(command);
  }

  @Override
  public List<StoredFileRef> createProductCertificateFiles(
      CreateProductCertificateFilesCommand command) {
    // 1) product certificate 생성 처리를 전용 서비스에 위임
    return productFileService.createProductCertificateFiles(command);
  }

  @Override
  public List<StoredFileRef> createProductImageFiles(CreateProductImageFilesCommand command) {
    // 1) product image 생성 처리를 전용 서비스에 위임
    return productFileService.createProductImageFiles(command);
  }

  @Override
  public void deleteProductFiles(DeleteProductFilesCommand command) {
    // 1) product 파일 삭제 처리를 전용 서비스에 위임
    productFileService.deleteProductFiles(command);
  }

  @Override
  public void enqueueProductFileCleanupOutbox(EnqueueProductFileCleanupCommand command) {
    // 1) cleanup outbox 적재를 전용 서비스에 위임
    productFileService.enqueueProductFileCleanupOutbox(command);
  }

  @Override
  public void deleteOwnedProductFilesByKeys(DeleteOwnedProductFilesCommand command) {
    // 1) 소유권 기반 product 파일 삭제를 전용 서비스에 위임
    productFileService.deleteOwnedProductFilesByKeys(command);
  }

  @Override
  public EnqueueProductFileCleanupCommand replaceProductFilesWithCleanupHandle(
      ReplaceProductFilesCommand command) {
    // 1) product 파일 교체 처리를 전용 서비스에 위임
    return productFileService.replaceProductFilesWithCleanupHandle(command);
  }

  @Override
  public List<FileSnapshot> createEmojiImageFiles(CreateEmojiFileCommand command) {
    // 1) emoji image 생성 처리를 전용 서비스에 위임
    return emojiFileService.createEmojiImageFiles(command);
  }

  @Override
  public List<FileSnapshot> replaceEmojiImageFiles(PatchEmojiFileCommand command) {
    // 1) emoji image 교체 처리를 전용 서비스에 위임
    return emojiFileService.replaceEmojiImageFiles(command);
  }

  @Override
  public void deleteEmojiImageFiles(DeleteEmojiFileCommand command) {
    emojiFileService.deleteEmojiImageFiles(command);
  }

  @Override
  public List<FileSnapshot> createMemeEmojiFile(CreateMemeEmojiImageCommand command) {
    // 1) meme-emoji image 생성 처리를 전용 서비스에 위임
    return memeEmojiFileService.createMemeEmojiImageFiles(command);
  }

  @Override
  public List<FileSnapshot> replaceMemeEmojiFile(PatchMemeEmojiImageCommand command) {
    // 1) meme-emoji image 교체 처리를 전용 서비스에 위임
    return memeEmojiFileService.replaceMemeEmojiImageFiles(command);
  }

  @Override
  public void deleteMemeEmojiFile(DeleteMemeEmojiImageCommand command) {
    memeEmojiFileService.deleteMemeEmojiImageFiles(command);
  }

  @Override
  public List<FileSnapshot> replaceUserFile(ReplaceUserFileCommand command) {
    // 1) user profile 파일 메타 동기화를 전용 서비스에 위임
    return userProfileFileService.replaceUserFile(command);
  }

  @Override
  public List<StoredFileRef> createPostImageFiles(CreatePostImageFilesCommand command) {
    return postFileService.createPostImageFiles(command);
  }

  @Override
  public List<StoredFileRef> replacePostImageFiles(ReplacePostImageFilesCommand command) {
    return postFileService.replacePostImageFiles(command);
  }

  @Override
  public void enqueuePostFileCleanupOutbox(EnqueueFileCleanupCommand command) {
    postFileService.enqueuePostFileCleanupOutbox(command);
  }

  @Override
  public FileSnapshot getSnapshotByPubId(String pubId) {
    return emojiFileService.getSnapshotByPubId(pubId);
  }

  @Override
  public EmojiFileCleanupCommand createEmojiImageFilesWithCleanupHandle(
      CreateEmojiFileCommand createEmojiFileCommand) {
    return emojiFileService.createEmojiImageFilesWithCleanupHandle(createEmojiFileCommand);
  }

  @Override
  public void enqueueEmojiFileCleanupOutbox(EmojiFileCleanupCommand command) {
    emojiFileService.enqueueEmojiFileCleanupOutbox(command);
  }
}
