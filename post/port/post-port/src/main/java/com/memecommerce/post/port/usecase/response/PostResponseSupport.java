package com.memecommerce.post.port.usecase.response;

import java.time.Instant;
import java.time.format.DateTimeFormatter;

final class PostResponseSupport {
  private PostResponseSupport() {}

  static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
