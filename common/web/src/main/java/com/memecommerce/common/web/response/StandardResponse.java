package com.memecommerce.common.web.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StandardResponse<T> {

  private final int statusCode;
  private final boolean ok;
  private final T data;

  // 생성자
  public StandardResponse(int statusCode, boolean ok, T data) {
    this.statusCode = statusCode;
    this.ok = ok;
    this.data = data;
  }

  public static <T> StandardResponse<T> ok(T data) {
    return new StandardResponse<>(200, true, data);
  }

//  public static StandardResponse<Void> noContent(){
//    return new StandardResponse<>(204, true, null);
//  }
}
