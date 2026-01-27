package com.memecommerce.file.port.usecase.result;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetFileOutboxResult {
  private final String id;
  private final String userSub;
  private final List<String> pkList;
  private final List<String> skList;
  private final long attempts;
}
