package com.memecommerce.payment.infra.toss.constants;

public final class TossPaymentsConstants {
  private TossPaymentsConstants() {}

  public static final String DEFAULT_BASE_URL = "https://api.tosspayments.com";
  public static final String PATH_CONFIRM = "/v1/payments/confirm";
  public static final String PATH_LOOKUP_FMT = "/v1/payments/%s";
  public static final String PATH_CANCEL_FMT = "/v1/payments/%s/cancel";
  public static final String HEADER_AUTHORIZATION = "Authorization";
  public static final String HEADER_CONTENT_TYPE = "Content-Type";
  public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";
  public static final String CONTENT_TYPE_JSON = "application/json";
  public static final String META_HTTP_STATUS = "_httpStatus";
  public static final String META_RAW = "_raw";
  public static final String META_PARSE_ERROR = "_parseError";
  public static final String FIELD_CODE = "code";
  public static final String FIELD_MESSAGE = "message";
  public static final String FIELD_PAYMENT_KEY = "paymentKey";
  public static final String FIELD_ORDER_ID = "orderId";
  public static final String FIELD_STATUS = "status";
  public static final String FIELD_TOTAL_AMOUNT = "totalAmount";
  public static final String FIELD_CURRENCY = "currency";
  public static final String FIELD_METHOD = "method";
  public static final String FIELD_COUNTRY = "country";
  public static final String FIELD_RECEIPT = "receipt";
  public static final String FIELD_APPROVED_AT = "approvedAt";
  public static final String FIELD_CANCELS = "cancels";
  public static final String FIELD_CANCEL_REASON = "cancelReason";
  public static final String FIELD_CANCELED_AT = "canceledAt";
  public static final String FIELD_CANCEL_AMOUNT = "cancelAmount";
  public static final String FIELD_TAX_FREE_AMOUNT = "taxFreeAmount";
  public static final String FIELD_CANCEL_STATUS = "cancelStatus";
}
