package com.memecommerce.platform.aws.ses;

import com.memecommerce.common.contract.ValidationAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ScheduleEmailCommand {
  private final String scheduleName;
  private final Instant sendAt;
  private final SendEmailCommand email;

  @Builder
  private ScheduleEmailCommand(String scheduleName, Instant sendAt, SendEmailCommand email) {
    ValidationAssert.requireNonBlank("scheduleName", scheduleName);
    if (!scheduleName.matches("[0-9A-Za-z_.-]{1,64}")) {
      throw new IllegalArgumentException("예약 이름은 영문, 숫자, _, ., -로 1~64자여야 합니다.");
    }
    this.scheduleName = scheduleName;
    this.sendAt = ValidationAssert.requireNonNull("sendAt", sendAt);
    this.email = ValidationAssert.requireNonNull("email", email);
  }

  public static ScheduleEmailCommand of(String scheduleName, Instant sendAt, SendEmailCommand email) {
    return ScheduleEmailCommand.builder()
        .scheduleName(scheduleName)
        .sendAt(sendAt)
        .email(email)
        .build();

  }
}
