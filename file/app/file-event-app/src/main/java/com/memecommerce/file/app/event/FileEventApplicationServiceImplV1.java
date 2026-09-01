package com.memecommerce.file.app.event;

import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.app.event.usecase.command.CreateEmojiDraftWorkflow;
import com.memecommerce.file.contract.app.FileEventApplicationServiceV1;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.contract.request.FileOutboxStreamRecord;
import com.memecommerce.file.contract.request.PublishFileOutboxToQueueRequest;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.service.EmojiFileEventServiceV1;
import com.memecommerce.file.port.event.usecase.command.CreateEmojiFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.EmojiFileCleanupEventCommand;
import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand.PublishFileOutboxStreamRecordCommand;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.file.port.event.usecase.command.ReplaceRoleProofFilesEventCommand;
import com.memecommerce.emoji.port.export.service.EmojiCommandOutboundPortV1;
import com.memecommerce.emoji.port.export.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.export.usecase.command.CreateEmojiPackCommand.EmojiImageCommand;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileEventApplicationServiceImplV1 implements FileEventApplicationServiceV1 {

  private final FileOutboxProcessorServiceV1 fileOutboxProcessorService;
  private final FileOutboxWorkflowPayloadConverter workflowPayloadConverter;
  private final Supplier<ProductCommandOutboundPortV1> productCommandOutboundPort;
  private final Supplier<UserQueryOutboundPortV1> userQueryOutboundPort;
  private final Supplier<EmojiCommandOutboundPortV1> emojiCommandOutboundPort;
  private final Supplier<EmojiFileEventServiceV1> emojiFileEventService;

  @Override
  public void publishFileOutbox(PublishFileOutboxToQueueRequest request) {
    List<PublishFileOutboxStreamRecordCommand> records = request.records().stream()
        .map(this::toCommand)
        .toList();

    fileOutboxProcessorService.publishToQueue(
        PublishFileOutboxToQueueCommand.ofList(records));
  }

  @Override
  public void consumeFileOutbox(FileOutboxQueueMessage message) {
    if ("PRODUCT_DRAFT_CREATE".equals(message.getEventType())) {
      consumeProductDraft(message.getOutboxId(), message.getEventType(), message.getPayload());
      return;
    }
    if ("EMOJI_DRAFT_CREATE".equals(message.getEventType())) {
      consumeEmojiDraft(message.getOutboxId(), message.getEventType(), message.getPayload());
      return;
    }
    if ("ROLE_PROOF_FILES_REPLACE".equals(message.getEventType())) {
      consumeRoleProofFiles(message.getOutboxId(), message.getEventType(), message.getPayload());
      return;
    }
    if ("FILE_UPLOAD_ONLY".equals(message.getEventType())) {
      consumeUploadOnly(message.getOutboxId());
      return;
    }
    if ("FILE_CLEANUP_REQUESTED".equals(message.getEventType())) {
      fileOutboxProcessorService.consume(
          FileOutboxQueueMessageCommand.of(
              message.getOutboxId(),
              message.getFileId(),
              message.getEventType(),
              message.getPayload()));
      return;
    }
    throw new IllegalArgumentException("Unsupported file outbox event type: " + message.getEventType());
  }

  private void consumeUploadOnly(String outboxId) {
    FileOutboxWorkflowResult outbox = fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private void consumeRoleProofFiles(
      String outboxId, String eventType, Map<String, Object> rawPayload) {
    FileOutboxWorkflowResult outbox = fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);
      Map<String, Object> payload = workflowPayloadConverter.normalize(eventType, rawPayload);
      FileOutboxWorkflowPayloadConverter.RoleProofFilesPayload roleProof =
          workflowPayloadConverter.toRoleProofFilesPayload(payload);
      UserFileIdentitySnapshot user = userQueryOutboundPort.get()
          .validateRoleApplicationOrThrow(outbox.getUserSub(), roleProof.role());
      fileOutboxProcessorService.replaceRoleProofFiles(
          ReplaceRoleProofFilesEventCommand.of(
              user.getSub(), user.getPubId(), user.getNickname(), roleProof.fileMetas()));
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private void consumeProductDraft(
      String outboxId, String eventType, Map<String, Object> rawPayload) {
    FileOutboxWorkflowResult outbox = fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      // 1) Presigned PUT으로 예약한 모든 object가 생성됐는지 확인
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);

      // 2) workflow payload를 Product export command로 변환
      Map<String, Object> payload = workflowPayloadConverter.normalize(eventType, rawPayload);
      productCommandOutboundPort.get().createDraft(
          workflowPayloadConverter.toCreateProductDraftCommand(payload));

      // 3) workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private void consumeEmojiDraft(
      String outboxId, String eventType, Map<String, Object> rawPayload) {
    FileOutboxWorkflowResult outbox = fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      // 1) Presigned PUT으로 예약한 모든 object가 생성됐는지 확인
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);

      // 2) workflow payload를 Emoji 생성 요청으로 변환한다.
      Map<String, Object> payload = workflowPayloadConverter.normalize(eventType, rawPayload);
      CreateEmojiDraftWorkflow workflow = workflowPayloadConverter.toCreateEmojiDraftWorkflow(payload);
      UserFileIdentitySnapshot user = resolveEmojiOwner(workflow);
      EmojiFileCleanupEventCommand cleanup = emojiFileEventService.get().createWithCleanupHandle(
          toCreateEmojiFileCommand(user, workflow));

      try {
        emojiCommandOutboundPort.get().create(toCreateEmojiPackCommand(user, workflow, cleanup));
      } catch (Exception exception) {
        emojiFileEventService.get().enqueueCleanup(cleanup);
        throw exception;
      }

      // 3) workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private static CreateEmojiFileEventCommand toCreateEmojiFileCommand(
      UserFileIdentitySnapshot user, CreateEmojiDraftWorkflow workflow) {
    List<CreateEmojiFileEventCommand.Item> files = workflow.getImages().stream()
        .map(image -> new CreateEmojiFileEventCommand.Item(
            image.size(), image.mimeType(), image.fileKey(), image.originalFilename()))
        .toList();
    return new CreateEmojiFileEventCommand(user.getSub(), user.getPubId(), user.getNickname(), files);
  }

  private UserFileIdentitySnapshot resolveEmojiOwner(CreateEmojiDraftWorkflow workflow) {
    if (workflow.hasOwnerIdentity()) {
      return UserFileIdentitySnapshot.of(
          workflow.getUserSub(), workflow.getNickname(), workflow.getPubId(), null);
    }
    // 기존 outbox row는 identity 필드가 없으므로 배포 후에도 재처리할 수 있게 한다.
    return userQueryOutboundPort.get().getUserFileIdentitySnapshot(workflow.getUserSub());
  }

  private static CreateEmojiPackCommand toCreateEmojiPackCommand(
      UserFileIdentitySnapshot user,
      CreateEmojiDraftWorkflow workflow,
      EmojiFileCleanupEventCommand cleanup) {
    List<EmojiFileCleanupEventCommand.Snapshot> snapshots = cleanup == null ? List.of() : cleanup.fileSnapshots();
    if (snapshots.size() != workflow.getImages().size()) {
      throw new IllegalStateException("Emoji 파일 메타데이터 생성 결과가 요청 이미지 수와 다릅니다.");
    }

    List<EmojiImageCommand> images = new ArrayList<>();
    for (int index = 0; index < snapshots.size(); index++) {
      EmojiFileCleanupEventCommand.Snapshot snapshot = snapshots.get(index);
      var image = workflow.getImages().get(index);
      images.add(new EmojiImageCommand(
          snapshot.id(), snapshot.key(), image.originalFilename(),
          snapshot.contentType(), snapshot.size(), image.primary()));
    }

    return CreateEmojiPackCommand.builder()
        .id(UUID.randomUUID().toString())
        .name(workflow.getName())
        .description(workflow.getDescription())
        .ownerSub(user.getSub())
        .ownerNickname(user.getNickname())
        .derivative(workflow.isDerivative())
        .images(images)
        .tags(CatalogTag.listOf(workflow.getTags()))
        .price(workflow.getPrice())
        .saleStartAt(workflow.getSaleStartAt())
        .saleEndAt(workflow.getSaleEndAt())
        .searchable(workflow.isSearchable())
        .searchBoostScore(0L)
        .build();
  }

  private PublishFileOutboxStreamRecordCommand toCommand(FileOutboxStreamRecord record) {
    return PublishFileOutboxStreamRecordCommand.of(
        record.id(),
        record.fileId(),
        record.type(),
        record.status(),
        record.payload(),
        record.createdAt()
    );
  }
}
