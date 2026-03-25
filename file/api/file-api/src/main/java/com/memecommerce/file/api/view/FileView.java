package com.memecommerce.file.api.view;

import com.memecommerce.file.port.usecase.result.PresignResult;
import lombok.Builder;

@Builder
public class FileView {
  public static FileView toView(){
    return FileView.builder().build();
  }

  public static FileView toView(PresignResult presignResult){
    return FileView.builder().build();
  }
}
