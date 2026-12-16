package com.memecommerce.file.app.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.service.MemeEmojiFileEventServiceV1;
import com.memecommerce.file.port.event.usecase.command.CreatePromotionImageFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.ReplaceRoleProofFilesEventCommand;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.file.port.event.usecase.result.MemeEmojiFileEventSnapshot;
import com.memecommerce.file.port.event.usecase.result.PromotionImageFileEventSnapshot;
import com.memecommerce.memeemoji.port.export.constant.MemeEmojiRoleAuthorities;
import com.memecommerce.memeemoji.port.export.service.MemeEmojiCommandOutboundPortV1;
import com.memecommerce.memeemoji.port.export.usecase.command.SubmitMemeEmojiFinalsCommand;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.usecase.command.SubmitPromotionFinalImageCommand;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class FileOutboxOtherWorkflowTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private final AtomicBoolean checked = new AtomicBoolean();
  private final AtomicBoolean completed = new AtomicBoolean();
  private final AtomicBoolean cleaned = new AtomicBoolean();
  private final AtomicBoolean failNotification = new AtomicBoolean();
  private final AtomicReference<ReplaceRoleProofFilesEventCommand> roleFiles =
      new AtomicReference<>();
  private final AtomicReference<CreatePromotionImageFileEventCommand> promotionFile =
      new AtomicReference<>();
  private final AtomicReference<SubmitPromotionFinalImageCommand> promotion =
      new AtomicReference<>();
  private final AtomicReference<SubmitMemeEmojiFinalsCommand> memeEmoji = new AtomicReference<>();

  @Test
  void roleProofFilesAreReplacedAfterUpload() throws Exception {
    service()
        .consumeFileOutbox(
            message(
                "ROLE_PROOF_FILES_REPLACE",
                Map.of(
                    "role",
                    "SELLER",
                    "message",
                    "proof",
                    "fileMetas",
                    List.of(
                        Map.of(
                            "key",
                            "private/role-doc.pdf",
                            "contentType",
                            "application/pdf",
                            "size",
                            123L)))));
    assertTrue(checked.get());
    assertEquals("private/role-doc.pdf", roleFiles.get().getFileMetas().get(0).getKey());
    assertTrue(completed.get());
  }

  @Test
  void promotionFinalImageReachesPromotionPort() throws Exception {
    service()
        .consumeFileOutbox(
            message(
                "PROMOTION_SUBMIT_FINAL_IMAGE",
                Map.of(
                    "promotionId",
                    "promotion-1",
                    "userSub",
                    "user-1",
                    "pubId",
                    "pub-1",
                    "nickname",
                    "owner",
                    "promotionImage",
                    Map.of(
                        "key", "public/promotion.png", "contentType", "image/png", "size", 123L),
                    "mobilePromotionImage", Map.of("key", "public/mobile.webp", "contentType", "image/webp", "size", 50L))));
    assertTrue(checked.get());
    assertEquals("public/mobile.webp", promotionFile.get().fileKey());
    assertEquals("public/promotion.png", promotion.get().image().key());
    assertEquals("public/mobile.webp", promotion.get().mobileImage().key());
    assertEquals(50L, promotion.get().mobileImage().size());
    assertNotNull(promotion.get());
    assertTrue(completed.get());
  }

  @Test
  void memeEmojiFinalImagesReachMemeEmojiPort() throws Exception {
    service()
        .consumeFileOutbox(
            message(
                "SUBMIT_MEME_EMOJI_PACK",
                Map.of(
                    "userSub",
                    "user-1",
                    "memeEmojiId",
                    "meme-1",
                    "images",
                    List.of(
                        Map.of(
                            "fileKey",
                            "public/meme.png",
                            "mimeType",
                            "image/png",
                            "size",
                            123L,
                            "originalFilename",
                            "meme.png",
                            "isPrimary",
                            true)))));
    assertTrue(checked.get());
    assertNotNull(memeEmoji.get());
    assertTrue(completed.get());
  }

  @Test
  void uploadOnlyCompletesAfterUploadCheck() throws Exception {
    service().consumeFileOutbox(message("FILE_UPLOAD_ONLY", Map.of()));
    assertTrue(checked.get());
    assertTrue(completed.get());
  }

  @Test
  void cleanupRequestReachesProcessor() throws Exception {
    service().consumeFileOutbox(message("FILE_CLEANUP_REQUESTED", Map.of()));
    assertTrue(cleaned.get());
  }

  @Test
  void notificationFailureDoesNotFailCompletedRoleProofWorkflow() throws Exception {
    failNotification.set(true);
    service()
        .consumeFileOutbox(
            message(
                "ROLE_PROOF_FILES_REPLACE",
                Map.of(
                    "role",
                    "SELLER",
                    "message",
                    "proof",
                    "fileMetas",
                    List.of(
                        Map.of(
                            "key",
                            "private/role-doc.pdf",
                            "contentType",
                            "application/pdf",
                            "size",
                            123L)))));
    assertNotNull(roleFiles.get());
    assertTrue(completed.get());
  }

  private FileEventApplicationServiceImplV1 service() {
    FileOutboxProcessorServiceV1 processor =
        proxy(
            FileOutboxProcessorServiceV1.class,
            (method, args) -> {
              return switch (method) {
                case "claimWorkflow" ->
                    Optional.of(
                        FileOutboxWorkflowResult.builder()
                            .id((String) args[0])
                            .userSub("user-1")
                            .expectedObjectKeys(List.of())
                            .build());
                case "requireExpectedObjectsUploaded" -> {
                  checked.set(true);
                  yield null;
                }
                case "replaceRoleProofFiles" -> {
                  roleFiles.set((ReplaceRoleProofFilesEventCommand) args[0]);
                  yield null;
                }
                case "createPromotionImageFile" -> {
                  promotionFile.set((CreatePromotionImageFileEventCommand) args[0]);
                  yield new PromotionImageFileEventSnapshot(
                      "file-" + ((CreatePromotionImageFileEventCommand) args[0]).fileKey(),
                      "public-bucket",
                      ((CreatePromotionImageFileEventCommand) args[0]).fileKey(),
                      ((CreatePromotionImageFileEventCommand) args[0]).contentType(),
                      ((CreatePromotionImageFileEventCommand) args[0]).size(),
                      Instant.now());
                }
                case "completeWorkflow" -> {
                  completed.set(true);
                  yield null;
                }
                case "consume" -> {
                  cleaned.set(true);
                  yield null;
                }
                default -> throw new AssertionError(method);
              };
            });
    UserQueryOutboundPortV1 users =
        proxy(
            UserQueryOutboundPortV1.class,
            (method, args) ->
                switch (method) {
                  case "validateRoleApplicationOrThrow" ->
                      UserFileIdentitySnapshot.of("user-1", "owner", "pub-1", "SELLER");
                  case "getIdentitySnapshot" ->
                      UserIdentitySnapshot.of(
                          "id-1", "user-1", MemeEmojiRoleAuthorities.ILLUSTRATOR, "owner");
                  default -> throw new AssertionError(method);
                });
    MemeEmojiFileEventServiceV1 memeFiles =
        proxy(
            MemeEmojiFileEventServiceV1.class,
            (method, args) -> {
              if (!"createMemeEmojiImageFiles".equals(method)) throw new AssertionError(method);
              return List.of(
                  new MemeEmojiFileEventSnapshot(
                      "file-1",
                      "public-bucket",
                      "public/meme.png",
                      "image/png",
                      Instant.now(),
                      123L));
            });
    MemeEmojiCommandOutboundPortV1 memes =
        proxy(
            MemeEmojiCommandOutboundPortV1.class,
            (method, args) -> {
              if (!"submitFinals".equals(method)) throw new AssertionError(method);
              memeEmoji.set((SubmitMemeEmojiFinalsCommand) args[0]);
              return null;
            });
    PromotionCommandOutboundPortV1 promotions =
        proxy(
            PromotionCommandOutboundPortV1.class,
            (method, args) -> {
              if (!"submitFinalImage".equals(method)) throw new AssertionError(method);
              promotion.set((SubmitPromotionFinalImageCommand) args[0]);
              return null;
            });
    NotificationCommandOutboundPortV1 notifications =
        proxy(
            NotificationCommandOutboundPortV1.class,
            (method, args) -> {
              if (failNotification.get())
                throw new IllegalStateException("notification unavailable");
              return null;
            });
    return new FileEventApplicationServiceImplV1(
        processor,
        new FileOutboxWorkflowPayloadConverter(JSON, Clock.systemUTC()),
        () -> null,
        () -> notifications,
        () -> users,
        () -> null,
        () -> null,
        () -> memes,
        () -> memeFiles,
        () -> promotions,
        () -> null);
  }

  private FileOutboxQueueMessage message(String type, Map<String, Object> workflow)
      throws Exception {
    return FileOutboxQueueMessage.of(
        "outbox-1", null, type, null, Map.of("workflowPayload", JSON.writeValueAsString(workflow)));
  }

  private interface Invocation {
    Object invoke(String method, Object[] args);
  }

  private static <T> T proxy(Class<T> type, Invocation invocation) {
    return type.cast(
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (proxy, method, args) -> invocation.invoke(method.getName(), args)));
  }
}
