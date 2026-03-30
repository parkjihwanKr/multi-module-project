package com.memecommerce.file.infra.constants;

public class ProductFileConstants {
  private ProductFileConstants(){}
  public static final long MAX_PRODUCT_CERT_BYTES = 10L * 1024 * 1024;
  public static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
  public static final String PDF_MIME = "application/pdf";
  public static final String PRODUCT_CERT_TYPE = "product-cert";
}
