package com.memecommerce.file.api.dto;

import lombok.Builder;

@Builder
public class FileView {
  public static FileView toView(){
    return FileView.builder().build();
  }
}
