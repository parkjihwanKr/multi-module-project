package com.memecommerce.platform.aws.ses;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.regex.Pattern;
import lombok.Getter;

@Getter
public final class SendEmailCommand {
  private static final Pattern EMAIL = Pattern.compile("^[^\\s<>@]+@[^\\s<>@]+\\.[^\\s<>@]+$");

  private final String fromAddress;
  private final String toAddress;
  private final String subject;
  private final String textBody;
  private final String htmlBody;

  private SendEmailCommand(String fromAddress, String toAddress, String subject,
      String textBody, String htmlBody) {
    this.fromAddress = requireAddress("fromAddress", fromAddress);
    this.toAddress = requireAddress("toAddress", toAddress);
    ValidationAssert.requireNonBlank("subject", subject);
    if (subject.indexOf('\r') >= 0 || subject.indexOf('\n') >= 0) {
      throw new IllegalArgumentException("이메일 제목에는 줄바꿈을 사용할 수 없습니다.");
    }
    ValidationAssert.requireNonNull("textBody", textBody);
    ValidationAssert.requireNonNull("htmlBody", htmlBody);
    if (textBody.isBlank() && htmlBody.isBlank()) {
      throw new IllegalArgumentException("이메일 본문은 하나 이상 입력해야 합니다.");
    }
    this.subject = subject;
    this.textBody = textBody;
    this.htmlBody = htmlBody;
  }

  public static SendEmailCommand of(String fromAddress, String toAddress, String subject,
      String textBody, String htmlBody) {
    return new SendEmailCommand(fromAddress, toAddress, subject, textBody, htmlBody);
  }

  public static SendEmailCommand text(String fromAddress, String toAddress, String subject,
      String textBody) {
    return of(fromAddress, toAddress, subject, textBody, "");
  }

  public static SendEmailCommand html(String fromAddress, String toAddress, String subject,
      String htmlBody) {
    return of(fromAddress, toAddress, subject, "", htmlBody);
  }

  private static String requireAddress(String fieldName, String address) {
    ValidationAssert.requireNonBlank(fieldName, address);
    String normalized = address.trim();
    if (!EMAIL.matcher(normalized).matches()) {
      throw new IllegalArgumentException(fieldName + "의 이메일 주소 형식이 올바르지 않습니다.");
    }
    return normalized;
  }
}
