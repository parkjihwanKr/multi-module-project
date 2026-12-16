package com.memecommerce.notification.app.email;

import com.memecommerce.notification.port.email.service.NotificationEmailApplicationServiceV1;
import com.memecommerce.notification.port.email.service.NotificationEmailScheduleServiceV1;
import com.memecommerce.notification.port.email.service.NotificationEmailServiceV1;
import com.memecommerce.notification.port.email.usecase.command.EmailDeliveryCommand;
import com.memecommerce.notification.port.email.usecase.request.ConsumeNotificationEmailRequest;
import com.memecommerce.notification.port.email.usecase.snapshot.EmailNotificationSnapshot;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationEmailApplicationServiceImplV1
    implements NotificationEmailApplicationServiceV1 {
  private final Clock clock;
  private final NotificationEmailServiceV1 service;
  private final NotificationEmailScheduleServiceV1 scheduler;
  private final String fromAddress;

  @Override
  public void consume(ConsumeNotificationEmailRequest request) {
    // 1) 저장된 계획을 우선 사용하여 재시도 시 시각과 본문을 고정한다.
    // elseGet 호출을 못 할 시, prepare(request) 호출
    EmailDeliveryCommand plan = service.getPlan(request).orElseGet(()-> prepare(request));
    if (plan.isScheduled()) return;

    // 2) 동일 내용의 기존 예약을 재사용하거나 새 예약을 등록한다.
    String scheduleArn = scheduler.schedule(plan);

    // 3) 전달 계획과 원본 Outbox를 같은 트랜잭션으로 완료한다.
    service.complete(plan, scheduleArn);
  }

  private EmailDeliveryCommand prepare(ConsumeNotificationEmailRequest request) {
    EmailNotificationSnapshot snapshot = service.getOutbox(request);

    Instant now = Instant.now(clock);
    // 예약 등록/재시도 여유를 두며 과거 시각 요청도 처음 준비할 때만 보정한다.
    Instant earliest = now.plusSeconds(120).truncatedTo(ChronoUnit.SECONDS);
    Instant requested = snapshot.getScheduledAt().orElse(earliest).truncatedTo(ChronoUnit.SECONDS);
    Instant sendAt = requested.isAfter(earliest) ? requested : earliest;
    return service.prepare(EmailDeliveryCommand.of(snapshot.getNotificationId(),
        scheduleName(snapshot.getNotificationId()), sendAt, fromAddress, snapshot.getRecipient(),
        snapshot.getSubject(), snapshot.getTextBody(), false));
  }

  private String scheduleName(String id) {
    try {
      return "email-" + HexFormat.of().formatHex(
          MessageDigest.getInstance("SHA-256")
              .digest(id.getBytes(StandardCharsets.UTF_8)))
          .substring(0, 58);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("이메일 예약 이름을 생성하지 못했습니다.", e);
    }
  }
}

