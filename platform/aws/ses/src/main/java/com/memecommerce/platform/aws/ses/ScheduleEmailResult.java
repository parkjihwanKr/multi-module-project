package com.memecommerce.platform.aws.ses;

import com.memecommerce.common.api.exception.GlobalValidationAssert;
import lombok.Getter;

/** 예약 등록 결과이며 이메일 발송 또는 배달 완료를 의미하지 않는다. */
@Getter
public final class ScheduleEmailResult {
  private final String scheduleArn;

  private ScheduleEmailResult(String scheduleArn) {
    GlobalValidationAssert.requireNonBlank("scheduleArn", scheduleArn);
    this.scheduleArn = scheduleArn;
  }

  public static ScheduleEmailResult of(String scheduleArn) {
    return new ScheduleEmailResult(scheduleArn);
  }
}
