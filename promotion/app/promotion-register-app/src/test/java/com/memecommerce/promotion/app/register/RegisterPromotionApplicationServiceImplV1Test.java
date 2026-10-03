package com.memecommerce.promotion.app.register;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.promotion.app.register.policy.RegisterPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.usecase.request.RegisterPromotionRequest;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.port.register.service.RegisterPromotionServiceV1;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class RegisterPromotionApplicationServiceImplV1Test {

  @Test
  void allowsRegistrationBeforeSundayTenPmButBlocksItAtTenPm() {
    Instant startAt = Instant.parse("2026-09-20T15:00:00Z");
    Instant endAt = Instant.parse("2026-09-27T14:59:00Z");

    assertDoesNotThrow(() -> new RegisterPromotionPolicyImplV1(
        Clock.fixed(Instant.parse("2026-09-20T12:59:00Z"), ZoneOffset.UTC)).validate(
            "seller-1", "emoji-1", startAt, endAt, ZoneOffset.ofHours(9),
            PromotionType.MAIN_BANNER, 0));

    PromotionCustomException exception = assertThrows(PromotionCustomException.class, () ->
        new RegisterPromotionPolicyImplV1(
            Clock.fixed(Instant.parse("2026-09-20T13:00:00Z"), ZoneOffset.UTC)).validate(
                "seller-1", "emoji-1", startAt, endAt, ZoneOffset.ofHours(9),
                PromotionType.MAIN_BANNER, 0));

    assertEquals("일요일 22:00부터 23:59까지는 프로모션을 신청할 수 없습니다.", exception.getMessage());
  }

  @Test
  void registersPromotionWhenItsPeriodIsWithinTheEmojiSalePeriod() {
    Instant now = Instant.parse("2026-09-15T10:00:00Z");
    RegisterPromotionServiceV1 registerService = proxy(RegisterPromotionServiceV1.class,
        (proxy, method, args) -> {
          if ("countOverlappingRegistrationPeriod".equals(method.getName())) return 0;
          if ("existsByTargetIdAndType".equals(method.getName())) return false;
          if ("register".equals(method.getName())) {
            var command = (com.memecommerce.promotion.port.register.usecase.command.RegisterPromotionCommand) args[0];
            return new PromotionFactory().register(
                command.getTargetType(), command.getTargetId(), command.getTargetName(), command.getTargetStatus(),
                command.getTargetSaleStartAt(), command.getTargetSaleEndAt(), command.getSub(),
                command.getType(), command.getTitle(), command.getDescription(), command.getPromotionFee(),
                command.getStartAt(), command.getEndAt(), now);
          }
          return null;
        });
    AtomicReference<CreateNotificationOutboxCommand> notificationCommand = new AtomicReference<>();
    NotificationOutboundPortV1 notificationOutboundPort = notificationCommand::set;

    RegisterPromotionApplicationServiceImplV1 service = new RegisterPromotionApplicationServiceImplV1(
        registerService,
        new RegisterPromotionPolicyImplV1(Clock.fixed(now, ZoneOffset.UTC)),
        notificationOutboundPort,
        "ADMIN");

    var response = service.register(RegisterPromotionRequest.of(
        "seller-1", "SELLER", "EMOJI", "b46604a5-aab7-4ee0-870c-7fd3c81e6d42", "고양이 이모지", "ON_SALE",
        "2026-09-15T00:00:00Z",
        "2026-09-30T23:59:59Z",
        "MAIN_BANNER", "프로모션#1", "프로모션#1", "35000",
        "2026-09-20T15:00:00Z",
        "2026-09-27T14:59:00Z",
        "Asia/Seoul"));

    assertEquals("EMOJI", response.getTargetType());
    assertEquals("b46604a5-aab7-4ee0-870c-7fd3c81e6d42", response.getTargetId());
    assertEquals("고양이 이모지", response.getTargetName());
    assertEquals("MAIN-BANNER", response.getType());
    assertEquals("PROMOTION_DRAFT_CREATED", notificationCommand.get().getEventType());
    assertEquals("ADMIN", notificationCommand.get().getTargetKey());
    assertEquals(response.getId(), notificationCommand.get().getSourceAggregateId());
  }

  @Test
  void blocksRegistrationWhenTheSameTargetAndPromotionTypeAlreadyExist() {
    RegisterPromotionServiceV1 registerService = proxy(RegisterPromotionServiceV1.class,
        (proxy, method, args) -> {
          if ("existsByTargetIdAndType".equals(method.getName())) return true;
          throw new AssertionError("중복 프로모션은 후속 등록 로직을 실행하면 안 됩니다.");
        });
    NotificationOutboundPortV1 notificationOutboundPort = command -> {
      throw new AssertionError("중복 프로모션은 알림 outbox를 만들면 안 됩니다.");
    };
    RegisterPromotionApplicationServiceImplV1 service = new RegisterPromotionApplicationServiceImplV1(
        registerService,
        new RegisterPromotionPolicyImplV1(Clock.fixed(Instant.parse("2026-09-15T10:00:00Z"), ZoneOffset.UTC)),
        notificationOutboundPort,
        "ADMIN");

    PromotionCustomException exception = assertThrows(PromotionCustomException.class, () ->
        service.register(registerRequest("MAIN_BANNER")));

    assertEquals("PROMOTION-006", exception.getErrorCode());
  }

  private static RegisterPromotionRequest registerRequest(String type) {
    return RegisterPromotionRequest.of(
        "seller-1", "SELLER", "EMOJI", "emoji-1", "고양이 이모지", "ON_SALE",
        "2026-09-15T00:00:00Z", "2026-09-30T23:59:59Z", type,
        "프로모션#1", "프로모션#1", "35000", "2026-09-20T15:00:00Z",
        "2026-09-27T14:59:00Z", "Asia/Seoul");
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }
}
