package com.memecommerce.file.app.event;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.port.export.service.EmojiCommandOutboundPortV1;
import com.memecommerce.emoji.port.export.usecase.command.CreateEmojiPackCommand;
import com.memecommerce.emoji.port.export.usecase.command.CreateEmojiPackCommand.EmojiImageCommand;
import com.memecommerce.file.app.event.constants.FileEventNotificationConstants;
import com.memecommerce.file.app.event.constants.FileOutboxEventConstants;
import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.app.event.usecase.command.CreateEmojiDraftWorkflow;
import com.memecommerce.file.app.event.usecase.command.SubmitMemeEmojiFinalWorkflow;
import com.memecommerce.file.app.event.usecase.command.SubmitPromotionFinalImageWorkflow;
import com.memecommerce.file.contract.app.FileEventApplicationServiceV1;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.contract.request.FileOutboxStreamRecord;
import com.memecommerce.file.contract.request.PublishFileOutboxToQueueRequest;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.port.event.service.EmojiFileEventServiceV1;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.service.MemeEmojiFileEventServiceV1;
import com.memecommerce.file.port.event.usecase.command.CreateEmojiFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.CreateMemeEmojiFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.CreatePromotionImageFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.EmojiFileCleanupEventCommand;
import com.memecommerce.file.port.event.usecase.command.FileOutboxQueueMessageCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand;
import com.memecommerce.file.port.event.usecase.command.PublishFileOutboxToQueueCommand.PublishFileOutboxStreamRecordCommand;
import com.memecommerce.file.port.event.usecase.command.ReplaceRoleProofFilesEventCommand;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.file.port.event.usecase.result.MemeEmojiFileEventSnapshot;
import com.memecommerce.file.port.event.usecase.result.PromotionImageFileEventSnapshot;
import com.memecommerce.inventory.port.export.usecase.command.CreateInventoryCommand;
import com.memecommerce.memeemoji.port.export.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.usecase.command.MemeEmojiImageCommand;
import com.memecommerce.memeemoji.port.export.usecase.command.SubmitMemeEmojiFinalsCommand;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendNotificationCommand;
import com.memecommerce.notification.port.usecase.constants.NotificationConstants;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import com.memecommerce.product.port.export.usecase.command.CreateProductDraftCommand;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.PromotionImageCommand;
import com.memecommerce.promotion.port.export.usecase.command.SubmitPromotionFinalImageCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileEventApplicationServiceImplV1 implements FileEventApplicationServiceV1 {

  private static final Logger LOGGER =
      Logger.getLogger(FileEventApplicationServiceImplV1.class.getName());

  private final FileOutboxProcessorServiceV1 fileOutboxProcessorService;
  private final FileOutboxWorkflowPayloadConverter workflowPayloadConverter;
  private final Supplier<ProductCommandOutboundPortV1> productCommandOutboundPort;
  private final Supplier<NotificationCommandOutboundPortV1> notificationCommandOutboundPort;
  private final Supplier<UserQueryOutboundPortV1> userQueryOutboundPort;
  private final Supplier<EmojiCommandOutboundPortV1> emojiCommandOutboundPort;
  private final Supplier<EmojiFileEventServiceV1> emojiFileEventService;
  private final Supplier<MemeEmojiCommandOutboundPortV1> memeEmojiCommandOutboundPort;
  private final Supplier<MemeEmojiFileEventServiceV1> memeEmojiFileEventService;
  private final Supplier<PromotionCommandOutboundPortV1> promotionCommandOutboundPort;
  private final Supplier<
          com.memecommerce.inventory.port.export.service.InventoryCommandOutboundPortV1>
      inventoryCommandOutboundPort;

  @Override
  public void publishFileOutbox(PublishFileOutboxToQueueRequest request) {
    // 1) Stream 레코드를 큐 발행 Command로 변환
    List<PublishFileOutboxStreamRecordCommand> records =
        request.records().stream().map(this::toCommand).toList();

    // 2) Outbox 이벤트를 큐로 발행
    fileOutboxProcessorService.publishToQueue(PublishFileOutboxToQueueCommand.ofList(records));
  }

  @Override
  public void consumeFileOutbox(FileOutboxQueueMessage message) {
    // 1) 이벤트 유형에 맞는 생성, 제출 또는 보상 Workflow로 분기
    if (FileOutboxEventConstants.PRODUCT_DRAFT_CLEANUP.equals(message.getEventType())) {
      consumeProductDraftCleanup(message.getOutboxId());
      return;
    }
    if (FileOutboxEventConstants.PRODUCT_DRAFT_CREATE.equals(message.getEventType())) {
      consumeProductDraft(message.getOutboxId(), message.getEventType(), message.getPayload());
      return;
    }
    if (FileOutboxEventConstants.PROMOTION_SUBMIT_FINAL_IMAGE.equals(message.getEventType())) {
      consumePromotionFinalImageSubmission(
          message.getOutboxId(), message.getEventType(), message.getPayload());
      return;
    }
    if (FileOutboxEventConstants.EMOJI_DRAFT_CREATE.equals(message.getEventType())) {
      consumeEmojiDraft(message.getOutboxId(), message.getEventType(), message.getPayload());
      return;
    }
    if (FileOutboxEventConstants.ROLE_PROOF_FILES_REPLACE.equals(message.getEventType())) {
      consumeRoleProofFiles(message.getOutboxId(), message.getEventType(), message.getPayload());
      return;
    }
    if (FileOutboxEventConstants.FILE_UPLOAD_ONLY.equals(message.getEventType())) {
      consumeUploadOnly(message.getOutboxId());
      return;
    }
    if (FileOutboxEventConstants.SUBMIT_MEME_EMOJI_PACK.equals(message.getEventType())) {
      consumeMemeEmojiFinalSubmission(
          message.getOutboxId(), message.getEventType(), message.getPayload());
      return;
    }
    if (FileOutboxEventConstants.FILE_CLEANUP_REQUESTED.equals(message.getEventType())) {
      fileOutboxProcessorService.consume(
          FileOutboxQueueMessageCommand.of(
              message.getOutboxId(),
              message.getFileId(),
              message.getEventType(),
              message.getPayload()));
      return;
    }
    // 2) 지원하지 않는 이벤트 유형 거절
    throw new FileCustomException(
        FileExceptionCode.UNSUPPORTED_OUTBOX_EVENT_TYPE, message.getEventType());
  }

  private void consumeUploadOnly(String outboxId) {
    FileOutboxWorkflowResult outbox =
        fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      // 1) 예약한 S3 객체의 업로드 완료 여부 확인
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);

      // 2) 파일 업로드 Workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      // 3) 실패 상태를 기록하여 재시도와 보상 처리를 이어간다.
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private void consumeMemeEmojiFinalSubmission(
      String outboxId, String eventType, Map<String, Object> rawPayload) {
    FileOutboxWorkflowResult outbox =
        fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      // 1) Presigned PUT으로 예약한 모든 object가 생성됐는지 확인
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);

      // 2) 실제 S3 key가 바인딩된 최종안 제출 요청을 밈모지 BC에 전달
      Map<String, Object> payload = workflowPayloadConverter.normalize(eventType, rawPayload);
      SubmitMemeEmojiFinalWorkflow workflow =
          workflowPayloadConverter.toSubmitMemeEmojiFinalWorkflow(expandEmojiArchive(outbox, payload, true));
      UserIdentitySnapshot illustrator =
          userQueryOutboundPort.get().getIdentitySnapshot(workflow.getUserSub());
      if (!MemeEmojiRoleAuthorities.ILLUSTRATOR.equals(illustrator.getRole())) {
        throw new FileCustomException(
            FileExceptionCode.UNAUTHORIZED_ROLE, "밈모지 최종안은 일러스트레이터만 제출할 수 있습니다.");
      }

      List<MemeEmojiFileEventSnapshot> fileSnapshots =
          memeEmojiFileEventService
              .get()
              .createMemeEmojiImageFiles(
                  new CreateMemeEmojiFileEventCommand(
                      illustrator.getSub(),
                      workflow.getMemeEmojiId(),
                      workflow.getImages().stream()
                          .map(
                              image ->
                                  new CreateMemeEmojiFileEventCommand.Item(
                                      image.size(),
                                      image.mimeType(),
                                      image.fileKey(),
                                      image.originalFilename(),
                                      image.primary()))
                          .toList()));
      if (fileSnapshots.size() != workflow.getImages().size()) {
        throw FileCustomException.operationFailed("밈모지 최종안 파일 메타데이터 생성 결과가 요청 이미지 수와 다릅니다.");
      }

      List<MemeEmojiImageCommand> imageRefs = new ArrayList<>();
      for (int index = 0; index < fileSnapshots.size(); index++) {
        MemeEmojiFileEventSnapshot file = fileSnapshots.get(index);
        imageRefs.add(
            MemeEmojiImageCommand.of(
                file.id(),
                file.bucket(),
                file.key(),
                file.contentType(),
                file.size(),
                workflow.getImages().get(index).isPrimary(),
                file.createdAt(),
                file.createdAt()));
      }
      memeEmojiCommandOutboundPort
          .get()
          .submitFinals(
              SubmitMemeEmojiFinalsCommand.of(
                  workflow.getMemeEmojiId(), illustrator.getNickname(), imageRefs));

      // 3) 최종안 제출 결과를 일러스트레이터에게 알린다.
      sendNotificationBestEffort(
          memeEmojiFinalSubmissionNotification(illustrator.getSub(), workflow.getMemeEmojiId()));

      // 4) workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      // 5) 실패 상태를 기록하여 재시도와 보상 처리를 이어간다.
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private void consumeRoleProofFiles(
      String outboxId, String eventType, Map<String, Object> rawPayload) {
    FileOutboxWorkflowResult outbox =
        fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      // 1) 권한 증빙 객체의 업로드 완료 여부 확인
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);

      // 2) 증빙 요청을 변환하고 사용자 권한 신청을 검증한 뒤 파일 정보를 저장한다.
      Map<String, Object> payload = workflowPayloadConverter.normalize(eventType, rawPayload);
      FileOutboxWorkflowPayloadConverter.RoleProofFilesPayload roleProof =
          workflowPayloadConverter.toRoleProofFilesPayload(payload);
      UserFileIdentitySnapshot user =
          userQueryOutboundPort
              .get()
              .validateRoleApplicationOrThrow(outbox.getUserSub(), roleProof.role());
      fileOutboxProcessorService.replaceRoleProofFiles(
          ReplaceRoleProofFilesEventCommand.of(
              user.getSub(), user.getPubId(), user.getNickname(), roleProof.fileMetas()));

      // 3) 권한 증빙 문서 등록 또는 수정 결과를 사용자에게 알린다.
      sendNotificationBestEffort(roleProofFilesNotification(user.getSub(), roleProof.role()));

      // 4) workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      // 5) 실패 상태를 기록하여 재시도와 보상 처리를 이어간다.
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private void consumeProductDraft(
      String outboxId, String eventType, Map<String, Object> rawPayload) {
    FileOutboxWorkflowResult outbox =
        fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      // 1) Presigned PUT으로 예약한 모든 object가 생성됐는지 확인
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);

      // 2) workflow payload를 Product export command로 변환
      Map<String, Object> payload =
          workflowPayloadConverter.normalize(
              eventType,
              outbox.getWorkflowPayload() == null
                  ? rawPayload
                  : Map.of("workflowPayload", outbox.getWorkflowPayload()));
      CreateProductDraftCommand createProductDraftCommand =
          workflowPayloadConverter.toCreateProductDraftCommand(payload).toBuilder()
              .sourceOutboxId(outboxId)
              .commerceCatalogOutboxId("PRODUCT_DRAFT#" + outboxId)
              .build();

      // 3) Product의 enum과 생성 정책은 Product outbound port에서 검증한다.
      ProductCommandOutboundPortV1 productPort = productCommandOutboundPort.get();
      productPort.validateDraft(createProductDraftCommand);
      fileOutboxProcessorService.createProductDraftFiles(
          workflowPayloadConverter.toCreateProductDraftFilesEventCommand(payload));

      // 4) 상품 공개 이벤트보다 먼저 옵션 재고를 멱등 생성한다.
      for (var variant : createProductDraftCommand.getVariants()) {
        inventoryCommandOutboundPort
            .get()
            .create(
                CreateInventoryCommand.forFileWorkflow(
                    createProductDraftCommand.getId(),
                    variant.getColor(),
                    variant.getSize(),
                    variant.getQuantity(),
                    outboxId));
      }
      ProductSnapshot product = productPort.createDraft(createProductDraftCommand);

      // 5) 생성된 상품 초안의 소유자에게 인앱 알림을 저장
      sendNotificationBestEffort(
          productDraftNotification(
              product.getOwnerSub(),
              product.getId(),
              product.getName(),
              createProductDraftCommand.getOwnerNickname()));

      // 6) workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      // 7) 실패 상태를 기록하여 재시도와 보상 처리를 이어간다.
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private void consumeProductDraftCleanup(String outboxId) {
    var outbox = fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;
    try {
      // 1) 보상 Outbox 유형과 원본 생성 흐름의 식별자 검증
      if (!FileOutboxEventConstants.PRODUCT_DRAFT_CLEANUP.equals(outbox.getEventType())
          || !outboxId.startsWith("PRODUCT_CLEANUP#"))
        throw FileCustomException.invalidArgument("상품 초안 보상 Outbox가 올바르지 않습니다.");
      String sourceOutboxId = outboxId.substring("PRODUCT_CLEANUP#".length());
      String productId = workflowPayloadConverter.failedProductId(outbox.getWorkflowPayload());
      var filesToCleanup = outbox;
      if (productId != null) {
        // 2) 상품 공개를 막고 해당 생성 흐름이 남긴 초안과 재고를 제거한다.
        var protectedKeys =
            productCommandOutboundPort.get().deleteFailedFileDraft(productId, sourceOutboxId);
        if (protectedKeys != null && !protectedKeys.isEmpty()) {
          filesToCleanup =
              outbox.toBuilder()
                  .expectedObjectKeys(
                      outbox.getExpectedObjectKeys().stream()
                          .filter(key -> !protectedKeys.contains(key))
                          .toList())
                  .build();
        }
        inventoryCommandOutboundPort.get().deleteFailedFileDraft(productId, sourceOutboxId);
      }

      // 3) 사용 중인 파일을 제외한 S3 객체와 파일 메타데이터 정리
      fileOutboxProcessorService.cleanupWorkflowFiles(filesToCleanup);

      // 4) 보상 Workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      // 5) 실패 상태를 기록하여 재시도와 보상 처리를 이어간다.
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private void consumePromotionFinalImageSubmission(
      String outboxId, String eventType, Map<String, Object> rawPayload) {
    FileOutboxWorkflowResult outbox =
        fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;
    try {
      // 1) 프로모션 최종 이미지의 업로드 완료 여부 확인
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);

      // 2) 최종 이미지 제출 Payload를 Workflow 입력으로 변환
      Map<String, Object> payload = workflowPayloadConverter.normalize(eventType, rawPayload);
      SubmitPromotionFinalImageWorkflow workflow =
          workflowPayloadConverter.toSubmitPromotionFinalImageWorkflow(payload);

      // 3) 업로드된 이미지의 파일 메타데이터 저장
      PromotionImageFileEventSnapshot file =
          fileOutboxProcessorService.createPromotionImageFile(
              new CreatePromotionImageFileEventCommand(
                  workflow.userSub(),
                  workflow.pubId(),
                  workflow.nickname(),
                  workflow.image().key(),
                  workflow.image().contentType(),
                  workflow.image().size()));

      // 4) 이미지 정보를 export Command로 변환하여 프로모션 최종안 제출
      PromotionImageCommand image =
          new PromotionImageCommand(
              file.fileId(),
              file.bucket(),
              file.key(),
              file.contentType(),
              file.size(),
              file.createdAt());
      PromotionImageCommand mobileImage = workflow.mobileImage() == null ? null
          : createPromotionImage(workflow, workflow.mobileImage());
      promotionCommandOutboundPort.get().submitFinalImage(mobileImage == null
          ? SubmitPromotionFinalImageCommand.forFinalsPending(workflow.promotionId(), image)
          : SubmitPromotionFinalImageCommand.forFinalsPending(workflow.promotionId(), image, mobileImage));

      // 5) 프로모션 최종안 제출 Workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      // 6) 실패 상태를 기록하여 재시도와 보상 처리를 이어간다.
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private PromotionImageCommand createPromotionImage(SubmitPromotionFinalImageWorkflow workflow,
      SubmitPromotionFinalImageWorkflow.PromotionImage image) {
    var file = fileOutboxProcessorService.createPromotionImageFile(
        new CreatePromotionImageFileEventCommand(workflow.userSub(), workflow.pubId(),
            workflow.nickname(), image.key(), image.contentType(), image.size()));
    return new PromotionImageCommand(file.fileId(), file.bucket(), file.key(),
        file.contentType(), file.size(), file.createdAt());
  }

  private void consumeEmojiDraft(
      String outboxId, String eventType, Map<String, Object> rawPayload) {
    FileOutboxWorkflowResult outbox =
        fileOutboxProcessorService.claimWorkflow(outboxId).orElse(null);
    if (outbox == null) return;

    try {
      // 1) Presigned PUT으로 예약한 모든 object가 생성됐는지 확인
      fileOutboxProcessorService.requireExpectedObjectsUploaded(outbox);

      // 2) workflow payload를 Emoji 생성 요청으로 변환한다.
      Map<String, Object> payload = workflowPayloadConverter.normalize(eventType, rawPayload);
      CreateEmojiDraftWorkflow workflow =
          workflowPayloadConverter.toCreateEmojiDraftWorkflow(expandEmojiArchive(outbox, payload, false));
      UserFileIdentitySnapshot user = resolveEmojiOwner(workflow);
      EmojiFileCleanupEventCommand cleanup =
          emojiFileEventService
              .get()
              .createWithCleanupHandle(toCreateEmojiFileCommand(user, workflow));
      CreateEmojiPackCommand createEmojiPackCommand =
          toCreateEmojiPackCommand(user, workflow, cleanup);

      try {
        emojiCommandOutboundPort.get().create(createEmojiPackCommand);
      } catch (Exception exception) {
        emojiFileEventService.get().enqueueCleanup(cleanup);
        throw exception;
      }

      // 3) 생성된 이모지 초안의 소유자에게 인앱 알림을 저장한다.
      sendNotificationBestEffort(
          emojiDraftNotification(
              createEmojiPackCommand.getOwnerSub(),
              createEmojiPackCommand.getId(),
              createEmojiPackCommand.getName()));

      // 4) workflow 완료
      fileOutboxProcessorService.completeWorkflow(outboxId);
    } catch (Exception exception) {
      // 5) 실패 상태를 기록하여 재시도와 보상 처리를 이어간다.
      fileOutboxProcessorService.failWorkflow(outbox, exception);
      throw exception;
    }
  }

  private Map<String, Object> expandEmojiArchive(
      FileOutboxWorkflowResult outbox, Map<String, Object> payload, boolean memeEmoji) {
    if (!(payload.get("workflowPayload") instanceof Map<?, ?> fields)
        || !(fields.get("archiveKey") instanceof String archiveKey)) {
      return payload;
    }
    if (!(fields.get("coverImage") instanceof Map<?, ?> cover)
        || !(cover.get("fileKey") instanceof String coverKey)) {
      throw FileCustomException.invalidArgument("대표 이미지 정보가 필요합니다.");
    }
    List<Map<?, ?>> images = new ArrayList<>();
    if (memeEmoji) images.add(cover);
    for (var image : fileOutboxProcessorService.unpackEmojiArchive(outbox, archiveKey, coverKey)) {
      images.add(Map.of("fileKey", image.key(), "originalFilename", image.name(),
          "mimeType", image.contentType(), "size", image.size(), "isPrimary", false));
    }
    Map<String, Object> expanded = new LinkedHashMap<>();
    fields.forEach((key, value) -> expanded.put(String.valueOf(key), value));
    expanded.put("images", images);
    Map<String, Object> result = new LinkedHashMap<>(payload);
    result.put("workflowPayload", expanded);
    return result;
  }

  private static CreateEmojiFileEventCommand toCreateEmojiFileCommand(
      UserFileIdentitySnapshot user, CreateEmojiDraftWorkflow workflow) {
    List<CreateEmojiFileEventCommand.Item> files =
        workflow.getImages().stream()
            .map(
                image ->
                    new CreateEmojiFileEventCommand.Item(
                        image.size(), image.mimeType(), image.fileKey(), image.originalFilename()))
            .toList();
    return new CreateEmojiFileEventCommand(
        user.getSub(), user.getPubId(), user.getNickname(), files);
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
    List<EmojiFileCleanupEventCommand.Snapshot> snapshots =
        cleanup == null ? List.of() : cleanup.fileSnapshots();
    if (snapshots.size() != workflow.getImages().size()) {
      throw FileCustomException.operationFailed("Emoji 파일 메타데이터 생성 결과가 요청 이미지 수와 다릅니다.");
    }

    List<EmojiImageCommand> images = new ArrayList<>();
    for (int index = 0; index < snapshots.size(); index++) {
      EmojiFileCleanupEventCommand.Snapshot snapshot = snapshots.get(index);
      var image = workflow.getImages().get(index);
      images.add(
          new EmojiImageCommand(
              snapshot.id(),
              snapshot.key(),
              image.originalFilename(),
              snapshot.contentType(),
              snapshot.size(),
              image.primary()));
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

  private void sendNotificationBestEffort(SendNotificationCommand command) {
    try {
      notificationCommandOutboundPort.get().send(command);
    } catch (Exception exception) {
      LOGGER.log(
          Level.WARNING,
          "File outbox 도메인 저장은 완료됐지만 알림 전송에 실패했습니다. eventType="
              + command.getEventType()
              + ", aggregateId="
              + command.getSourceAggregateId(),
          exception);
    }
  }

  private static SendNotificationCommand productDraftNotification(
      String recipientSub, String productId, String productName, String ownerNickname) {
    return SendNotificationCommand.builder()
        .sourceDomain(NotificationConstants.SOURCE_DOMAIN_PRODUCT)
        .sourceAggregateType(NotificationConstants.SOURCE_AGGREGATE_TYPE_PRODUCT)
        .sourceAggregateId(productId)
        .eventType(NotificationConstants.EVENT_TYPE_PRODUCT_DRAFT_CREATED)
        .category(NotificationConstants.CATEGORY_PRODUCT_DRAFT)
        .audienceType("USER")
        .senderAudienceType("SYSTEM")
        .channel("IN_APP")
        .severity("NORMAL")
        .recipientSub(recipientSub)
        .senderSub(FileEventNotificationConstants.SYSTEM_SUB)
        .templateCode(NotificationConstants.EVENT_TYPE_PRODUCT_DRAFT_CREATED)
        .title(FileEventNotificationConstants.PRODUCT_DRAFT_TITLE)
        .message(
            FileEventNotificationConstants.PRODUCT_DRAFT_MESSAGE.formatted(
                ownerNickname, productName))
        .dedupeKey(FileEventNotificationConstants.PRODUCT_DRAFT_DEDUPE_KEY.formatted(productId))
        .metadataJson(
            "{\"productId\":\"%s\",\"productName\":\"%s\",\"ownerNickname\":\"%s\"}"
                .formatted(productId, productName, ownerNickname))
        .payloadJson(
            "{\"productId\":\"%s\",\"eventType\":\"%s\"}"
                .formatted(productId, NotificationConstants.EVENT_TYPE_PRODUCT_DRAFT_CREATED))
        .build();
  }

  private static SendNotificationCommand emojiDraftNotification(
      String recipientSub, String emojiPackId, String emojiPackName) {
    return SendNotificationCommand.builder()
        .sourceDomain(NotificationConstants.SOURCE_DOMAIN_EMOJI)
        .sourceAggregateType(NotificationConstants.SOURCE_AGGREGATE_TYPE_EMOJI_PACK)
        .sourceAggregateId(emojiPackId)
        .eventType(NotificationConstants.EVENT_TYPE_EMOJI_DRAFT_CREATED)
        .category(NotificationConstants.CATEGORY_EMOJI_DRAFT)
        .audienceType("USER")
        .senderAudienceType("SYSTEM")
        .channel("IN_APP")
        .severity("NORMAL")
        .recipientSub(recipientSub)
        .senderSub(FileEventNotificationConstants.SYSTEM_SUB)
        .templateCode(NotificationConstants.EVENT_TYPE_EMOJI_DRAFT_CREATED)
        .title(FileEventNotificationConstants.EMOJI_DRAFT_TITLE)
        .message(FileEventNotificationConstants.EMOJI_DRAFT_MESSAGE.formatted(emojiPackName))
        .dedupeKey(FileEventNotificationConstants.EMOJI_DRAFT_DEDUPE_KEY.formatted(emojiPackId))
        .metadataJson(
            "{\"emojiPackId\":\"%s\",\"emojiPackName\":\"%s\"}"
                .formatted(emojiPackId, emojiPackName))
        .payloadJson(
            "{\"emojiPackId\":\"%s\",\"eventType\":\"%s\"}"
                .formatted(emojiPackId, NotificationConstants.EVENT_TYPE_EMOJI_DRAFT_CREATED))
        .build();
  }

  private static SendNotificationCommand roleProofFilesNotification(
      String recipientSub, String role) {
    return SendNotificationCommand.builder()
        .sourceDomain(NotificationConstants.SOURCE_DOMAIN_FILE)
        .sourceAggregateType(NotificationConstants.SOURCE_AGGREGATE_TYPE_ROLE_PROOF_FILES)
        .sourceAggregateId(recipientSub)
        .eventType(NotificationConstants.EVENT_TYPE_ROLE_PROOF_FILES_REPLACED)
        .category(NotificationConstants.CATEGORY_ROLE_PROOF_FILES)
        .audienceType("USER")
        .senderAudienceType("SYSTEM")
        .channel("IN_APP")
        .severity("NORMAL")
        .recipientSub(recipientSub)
        .senderSub(FileEventNotificationConstants.SYSTEM_SUB)
        .templateCode(NotificationConstants.EVENT_TYPE_ROLE_PROOF_FILES_REPLACED)
        .title(FileEventNotificationConstants.ROLE_PROOF_FILES_TITLE)
        .message(FileEventNotificationConstants.ROLE_PROOF_FILES_MESSAGE.formatted(role))
        .dedupeKey(
            FileEventNotificationConstants.ROLE_PROOF_FILES_DEDUPE_KEY.formatted(
                recipientSub, role))
        .metadataJson("{\"role\":\"%s\"}".formatted(role))
        .payloadJson(
            "{\"role\":\"%s\",\"eventType\":\"%s\"}"
                .formatted(role, NotificationConstants.EVENT_TYPE_ROLE_PROOF_FILES_REPLACED))
        .build();
  }

  private static SendNotificationCommand memeEmojiFinalSubmissionNotification(
      String recipientSub, String memeEmojiId) {
    return SendNotificationCommand.builder()
        .sourceDomain(NotificationConstants.SOURCE_DOMAIN_MEME_EMOJI)
        .sourceAggregateType(NotificationConstants.SOURCE_AGGREGATE_TYPE_MEME_EMOJI)
        .sourceAggregateId(memeEmojiId)
        .eventType(NotificationConstants.EVENT_TYPE_MEME_EMOJI_FINALS_SUBMITTED)
        .category(NotificationConstants.CATEGORY_MEME_EMOJI_FINALS)
        .audienceType("USER")
        .senderAudienceType("SYSTEM")
        .channel("IN_APP")
        .severity("NORMAL")
        .recipientSub(recipientSub)
        .senderSub(FileEventNotificationConstants.SYSTEM_SUB)
        .templateCode(NotificationConstants.EVENT_TYPE_MEME_EMOJI_FINALS_SUBMITTED)
        .title(FileEventNotificationConstants.MEME_EMOJI_FINALS_TITLE)
        .message(FileEventNotificationConstants.MEME_EMOJI_FINALS_MESSAGE)
        .dedupeKey(
            FileEventNotificationConstants.MEME_EMOJI_FINALS_DEDUPE_KEY.formatted(memeEmojiId))
        .metadataJson("{\"memeEmojiId\":\"%s\"}".formatted(memeEmojiId))
        .payloadJson(
            "{\"memeEmojiId\":\"%s\",\"eventType\":\"%s\"}"
                .formatted(
                    memeEmojiId, NotificationConstants.EVENT_TYPE_MEME_EMOJI_FINALS_SUBMITTED))
        .build();
  }

  private static SendNotificationCommand promotionDraftNotification(
      String adminSub, String promotionId, String title, String ownerNickname) {
    return SendNotificationCommand.builder()
        .sourceDomain(NotificationConstants.SOURCE_DOMAIN_PROMOTION)
        .sourceAggregateType(NotificationConstants.SOURCE_AGGREGATE_TYPE_PROMOTION)
        .sourceAggregateId(promotionId)
        .eventType(NotificationConstants.EVENT_TYPE_PROMOTION_DRAFT_CREATED)
        .category(NotificationConstants.CATEGORY_PROMOTION_DRAFT)
        .audienceType("ADMIN")
        .senderAudienceType("SYSTEM")
        .channel("IN_APP")
        .severity("NORMAL")
        .recipientSub(adminSub)
        .senderSub(FileEventNotificationConstants.SYSTEM_SUB)
        .templateCode(NotificationConstants.EVENT_TYPE_PROMOTION_DRAFT_CREATED)
        .title(FileEventNotificationConstants.PROMOTION_DRAFT_TITLE)
        .message(
            FileEventNotificationConstants.PROMOTION_DRAFT_MESSAGE.formatted(ownerNickname, title))
        .dedupeKey(
            FileEventNotificationConstants.PROMOTION_DRAFT_DEDUPE_KEY.formatted(
                promotionId, adminSub))
        .metadataJson(
            "{\"promotionId\":\"%s\",\"ownerNickname\":\"%s\"}"
                .formatted(promotionId, ownerNickname))
        .payloadJson(
            "{\"promotionId\":\"%s\",\"eventType\":\"%s\"}"
                .formatted(promotionId, NotificationConstants.EVENT_TYPE_PROMOTION_DRAFT_CREATED))
        .build();
  }

  private PublishFileOutboxStreamRecordCommand toCommand(FileOutboxStreamRecord record) {
    return PublishFileOutboxStreamRecordCommand.of(
        record.id(),
        record.fileId(),
        record.type(),
        record.status(),
        record.payload(),
        record.createdAt());
  }
}
