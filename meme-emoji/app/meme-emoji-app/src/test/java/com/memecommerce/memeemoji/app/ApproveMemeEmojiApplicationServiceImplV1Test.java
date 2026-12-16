package com.memecommerce.memeemoji.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.SerializeProductCatalogCommand;
import com.memecommerce.emoji.port.export.service.EmojiQueryOutboundPortV1;
import com.memecommerce.meme.port.export.MemeQueryOutboundPortV1;
import com.memecommerce.meme.port.usecase.snapshot.MemeSnapshot;
import com.memecommerce.memeemoji.app.policy.MemeEmojiPolicies;
import com.memecommerce.memeemoji.app.policy.approve.ApproveMemeEmojiFinalByAdminPolicy;
import com.memecommerce.memeemoji.contract.usecase.request.ApproveMemeEmojiFinalRequest;
import com.memecommerce.memeemoji.contract.usecase.request.FinalMemeEmojiImageDecisionRequest;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.service.MemeEmojiCommandServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiQueryServiceV1;
import com.memecommerce.memeemoji.port.service.MemeEmojiTxnServiceV1;
import com.memecommerce.memeemoji.port.usecase.command.txn.ApproveMemeEmojiFinalTxnCommand;
import com.memecommerce.memeemoji.port.usecase.result.ApproveMemeEmojiTxnResult;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ApproveMemeEmojiApplicationServiceImplV1Test {

  @Test
  void approveFinalByAdmin_writesPaymentPendingCatalogOutboxPayloadWithFinalApprovalTransaction() {
    MemeEmojiQueryServiceV1 queryService = mock(MemeEmojiQueryServiceV1.class);
    MemeEmojiTxnServiceV1 txnService = mock(MemeEmojiTxnServiceV1.class);
    UserQueryOutboundPortV1 userPort = mock(UserQueryOutboundPortV1.class);
    CommerceCatalogOutboxOutboundPortV1 catalogOutboxPort =
        mock(CommerceCatalogOutboxOutboundPortV1.class);
    MemeEmojiPolicies policies = mock(MemeEmojiPolicies.class);
    ApproveMemeEmojiFinalByAdminPolicy adminPolicy =
        mock(ApproveMemeEmojiFinalByAdminPolicy.class);
    MemeQueryOutboundPortV1 memeQueryOutboundPort = mock(MemeQueryOutboundPortV1.class);
    EmojiQueryOutboundPortV1 emojiQueryOutboundPort = mock(EmojiQueryOutboundPortV1.class);
    MemeEmojiPack pack = pack();

    when(queryService.getById("meme-emoji-1")).thenReturn(pack);
    when(userPort.getIdentitySnapshot("admin-1")).thenReturn(
        UserIdentitySnapshot.of("user-1", "admin-1", "ADMIN", "관리자"));
    when(userPort.getNickname("owner-1")).thenReturn("판매자");
    when(policies.approveFinalByAdmin()).thenReturn(adminPolicy);
    when(memeQueryOutboundPort.getById("meme-1")).thenReturn(MemeSnapshot.builder()
        .id("meme-1").name("밈").description("설명").build());
    when(emojiQueryOutboundPort.getSnapshotById("emoji-1")).thenReturn(
        com.memecommerce.emoji.port.export.snapshot.EmojiPackSnapshot.builder()
            .id("emoji-1").name("이모지").description("설명").ownerSub("owner-1")
            .imageKeys(List.of()).price(BigDecimal.ONE).isDerivative(false).build());
    when(catalogOutboxPort.generateId()).thenReturn("catalog-outbox-1");
    when(catalogOutboxPort.serialize(any())).thenReturn("{\"id\":\"meme-emoji-1\"}");
    when(txnService.approveFinal(any())).thenReturn(ApproveMemeEmojiTxnResult.of(
        "meme-emoji-1", "owner-1", MemeEmojiPackStatus.PAYMENT_PENDING,
        "판매 밈모지", Instant.parse("2026-09-09T00:00:00Z")));

    ApproveMemeEmojiApplicationServiceImplV1 service =
        new ApproveMemeEmojiApplicationServiceImplV1(
            queryService,
            mock(MemeEmojiCommandServiceV1.class),
            txnService,
            policies,
            memeQueryOutboundPort,
            emojiQueryOutboundPort,
            userPort,
            mock(MemeEmojiNotificationOrchestrator.class),
            catalogOutboxPort);

    service.approveFinalByAdmin(ApproveMemeEmojiFinalRequest.of(
        "admin-1", "meme-emoji-1", List.of(
            FinalMemeEmojiImageDecisionRequest.of("image-1", true, null))));

    ArgumentCaptor<SerializeProductCatalogCommand> payload =
        ArgumentCaptor.forClass(SerializeProductCatalogCommand.class);
    verify(catalogOutboxPort).serialize(payload.capture());
    assertEquals("meme-emoji-1", payload.getValue().getId());
    assertEquals("100", payload.getValue().getPrice());
    assertEquals("PAYMENT_PENDING", payload.getValue().getStatus());
    assertEquals("cover.png", payload.getValue().getCoverImageKey());

    ArgumentCaptor<ApproveMemeEmojiFinalTxnCommand> transaction =
        ArgumentCaptor.forClass(ApproveMemeEmojiFinalTxnCommand.class);
    verify(txnService).approveFinal(transaction.capture());
    assertEquals(MemeEmojiPackStatus.PAYMENT_PENDING, transaction.getValue().getToStatus());
    assertEquals("catalog-outbox-1", transaction.getValue().getCatalogOutboxId());
    assertEquals("{\"id\":\"meme-emoji-1\"}", transaction.getValue().getCatalogPayloadToJson());
  }

  private static MemeEmojiPack pack() {
    Instant now = Instant.parse("2026-09-09T00:00:00Z");
    MemeEmojiImageRef image = MemeEmojiImageRef.of(
        "image-1", "bucket", "cover.png", "image/png", 1L, true, now, now);
    return MemeEmojiPack.builder()
        .id("meme-emoji-1")
        .memeId("meme-1")
        .emojiId("emoji-1")
        .name("판매 밈모지")
        .description("설명")
        .price(new BigDecimal("100"))
        .status(MemeEmojiPackStatus.FINAL_OWNER_APPROVED)
        .createdAt(now)
        .updatedAt(now)
        .ver(1L)
        .ownerSub("owner-1")
        .memeEmojiImageRefs(List.of(image))
        .tags(List.of())
        .searchable(true)
        .searchBoostScore(0L)
        .saleStartAt(now)
        .saleEndAt(now.plusSeconds(86_400L))
        .build();
  }
}
