package com.memecommerce.user.wiring.file;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.file.infra.export.service.RoleProofFileService;
import com.memecommerce.file.infra.export.service.UserProfileFileService;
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
import com.memecommerce.file.port.export.usecase.command.user.ReplaceRoleProofFilesCommand;
import com.memecommerce.file.port.export.usecase.command.user.ReplaceUserFileCommand;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class UserFileOutboundPort implements FileOutboundPortV1 {

  private final RoleProofFileService roleProofFileService;
  private final UserProfileFileService userProfileFileService;

  @Override
  public List<FileSnapshot> replaceRoleProofFiles(ReplaceRoleProofFilesCommand command) {
    return roleProofFileService.replaceRoleProofFiles(command);
  }

  @Override
  public List<FileSnapshot> replaceUserFile(ReplaceUserFileCommand command) {
    return userProfileFileService.replaceUserFile(command);
  }

  @Override
  public EnqueueProductFileCleanupCommand createProductFilesWithCleanupHandle(
      CreateProductFilesCommand command) {
    throw unsupported();
  }

  @Override
  public List<StoredFileRef> createProductCertificateFiles(
      CreateProductCertificateFilesCommand command) {
    throw unsupported();
  }

  @Override
  public List<StoredFileRef> createProductImageFiles(CreateProductImageFilesCommand command) {
    throw unsupported();
  }

  @Override
  public void deleteProductFiles(DeleteProductFilesCommand command) {
    throw unsupported();
  }

  @Override
  public void enqueueProductFileCleanupOutbox(EnqueueProductFileCleanupCommand command) {
    throw unsupported();
  }

  @Override
  public void deleteOwnedProductFilesByKeys(DeleteOwnedProductFilesCommand command) {
    throw unsupported();
  }

  @Override
  public EnqueueProductFileCleanupCommand replaceProductFilesWithCleanupHandle(
      ReplaceProductFilesCommand command) {
    throw unsupported();
  }

  @Override
  public List<FileSnapshot> createEmojiImageFiles(CreateEmojiFileCommand command) {
    throw unsupported();
  }

  @Override
  public List<FileSnapshot> replaceEmojiImageFiles(PatchEmojiFileCommand command) {
    throw unsupported();
  }

  @Override
  public void deleteEmojiImageFiles(DeleteEmojiFileCommand command) {
    throw unsupported();
  }

  @Override
  public List<FileSnapshot> createMemeEmojiFile(CreateMemeEmojiImageCommand command) {
    throw unsupported();
  }

  @Override
  public List<FileSnapshot> replaceMemeEmojiFile(PatchMemeEmojiImageCommand command) {
    throw unsupported();
  }

  @Override
  public void deleteMemeEmojiFile(DeleteMemeEmojiImageCommand command) {
    throw unsupported();
  }

  @Override
  public List<StoredFileRef> createPostImageFiles(CreatePostImageFilesCommand command) {
    throw unsupported();
  }

  @Override
  public List<StoredFileRef> replacePostImageFiles(ReplacePostImageFilesCommand command) {
    throw unsupported();
  }

  @Override
  public void enqueuePostFileCleanupOutbox(EnqueueFileCleanupCommand command) {
    throw unsupported();
  }

  @Override
  public FileSnapshot getSnapshotByPubId(String pubId) {
    throw unsupported();
  }

  @Override
  public EmojiFileCleanupCommand createEmojiImageFilesWithCleanupHandle(
      CreateEmojiFileCommand createEmojiFileCommand) {
    throw unsupported();
  }

  @Override
  public void enqueueEmojiFileCleanupOutbox(EmojiFileCleanupCommand command) {
    throw unsupported();
  }

  private UnsupportedOperationException unsupported() {
    return new UnsupportedOperationException("UserFileOutboundPort only supports user file flows.");
  }
}
