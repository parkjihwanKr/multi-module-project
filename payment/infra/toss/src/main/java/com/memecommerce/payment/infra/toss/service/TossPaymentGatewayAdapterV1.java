package com.memecommerce.payment.infra.toss.service;

import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_APPROVED_AT;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_CANCELED_AT;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_CANCELS;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_CANCEL_AMOUNT;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_CANCEL_REASON;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_CANCEL_STATUS;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_CODE;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_COUNTRY;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_CURRENCY;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_MESSAGE;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_METHOD;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_ORDER_ID;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_PAYMENT_KEY;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_RECEIPT;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_STATUS;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_TAX_FREE_AMOUNT;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.FIELD_TOTAL_AMOUNT;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.META_HTTP_STATUS;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.META_PARSE_ERROR;
import static com.memecommerce.payment.infra.toss.constants.TossPaymentsConstants.META_RAW;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.memecommerce.payment.gateway.toss.TossPaymentGatewayPortV1;
import com.memecommerce.payment.gateway.toss.usecase.command.CancelTossPaymentCommand;
import com.memecommerce.payment.gateway.toss.usecase.command.ConfirmTossPaymentCommand;
import com.memecommerce.payment.infra.toss.client.TossPaymentsClient;
import com.memecommerce.payment.port.usecase.result.provider.ConfirmProviderResult;
import com.memecommerce.payment.port.usecase.result.provider.LookupProviderPaymentResult;
import com.memecommerce.payment.port.usecase.result.provider.RefundProviderResult;
import com.memecommerce.platform.json.JsonNodes;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TossPaymentGatewayAdapterV1 implements TossPaymentGatewayPortV1 {
  private static final String TOSS = "TOSS";

  private final TossPaymentsClient http;

  @Override
  public ConfirmProviderResult confirm(ConfirmTossPaymentCommand command) {
    ObjectNode resp;
    try {
      resp = http.confirm(
          command.getPaymentKey(), command.getOrderId(), command.getAmount(), command.getIdempotencyKey());
    } catch (Exception e) {
      throw new IllegalStateException("PG 승인 결과를 확인할 수 없습니다.", e);
    }

    int httpStatus = resp.path(META_HTTP_STATUS).asInt();
    // 2XX 결과가 나오지 않는다면, Exception
    // 302 리디렉션도 포함이니까, 확장되지 않았다.의 의미가 더 적절함.
    if (httpStatus < 200 || httpStatus >= 300)
      throw new IllegalStateException("PG 승인 결과가 확정되지 않았습니다. 결제 조회로 확인해야 합니다.");

    return new ConfirmProviderResult(
        TOSS,
        command.getPaymentKey(),
        JsonNodes.text(resp, FIELD_RECEIPT),
        JsonNodes.text(resp, FIELD_APPROVED_AT),
        JsonNodes.text(resp, FIELD_STATUS),
        JsonNodes.longOrNull(resp, FIELD_TOTAL_AMOUNT),
        JsonNodes.text(resp, FIELD_CURRENCY),
        JsonNodes.text(resp, FIELD_METHOD));
  }

  @Override
  public Optional<LookupProviderPaymentResult> lookup(String paymentKey) {
    final ObjectNode response;
    try {
      response = http.lookup(paymentKey);
    } catch (Exception e) {
      throw new IllegalStateException("PG 결제 조회에 실패했습니다.", e);
    }
    int code = response.path(META_HTTP_STATUS).asInt();
    if (code == 404) return java.util.Optional.empty();
    if (code < 200 || code >= 300)
      throw new IllegalStateException("PG 결제 조회에 실패했습니다. HTTP " + code);
    return Optional.of(
        new LookupProviderPaymentResult(
            JsonNodes.text(response, FIELD_ORDER_ID),
            JsonNodes.text(response, FIELD_PAYMENT_KEY),
            JsonNodes.text(response, FIELD_STATUS),
            JsonNodes.longOrNull(response, FIELD_TOTAL_AMOUNT),
            JsonNodes.text(response, FIELD_CURRENCY),
            JsonNodes.text(response, FIELD_METHOD),
            JsonNodes.text(response, FIELD_APPROVED_AT),
            JsonNodes.text(response, FIELD_RECEIPT)));
  }

  @Override
  public RefundProviderResult cancel(CancelTossPaymentCommand cmd) {
    final ObjectNode resp;

    try {
      resp =
          http.cancel(
              cmd.getPaymentKey(),
              cmd.getCancelAmount().longValue(),
              cmd.getCancelReason(),
              cmd.getIdempotencyKey());
    } catch (Exception e) {
      throw new RuntimeException("TOSS cancel call failed: " + e.getMessage(), e);
    }

    int httpStatus = JsonNodes.intOrDefault(resp, META_HTTP_STATUS, 0);
    if (httpStatus / 100 != 2) {
      String code = resp.path(FIELD_CODE).asText("");
      String message = resp.path(FIELD_MESSAGE).asText("");
      String raw = resp.path(META_RAW).asText("");
      String parseError = resp.path(META_PARSE_ERROR).asText("");

      throw new RuntimeException(
          "TOSS cancel rejected. httpStatus="
              + httpStatus
              + (code.isBlank() ? "" : ", code=" + code)
              + (message.isBlank() ? "" : ", message=" + message)
              + (parseError.isBlank() ? "" : ", parseError=" + parseError)
              + (raw.isBlank() ? "" : ", raw=" + raw));
    }

    JsonNode cancels = resp.path(FIELD_CANCELS);
    JsonNode lastCancel = JsonNodes.lastArrayElement(cancels);
    if (lastCancel == null || lastCancel.isMissingNode() || lastCancel.isNull()) {
      throw new RuntimeException(
          "TOSS cancel succeeded (2xx) but cancels[] is missing. resp=" + resp);
    }

    return RefundProviderResult.of(
        TOSS,
        JsonNodes.text(resp, FIELD_PAYMENT_KEY),
        JsonNodes.text(resp, FIELD_ORDER_ID),
        JsonNodes.text(resp, FIELD_CURRENCY),
        JsonNodes.text(resp, FIELD_METHOD),
        JsonNodes.text(resp, FIELD_STATUS),
        JsonNodes.text(resp, FIELD_COUNTRY),
        lastCancel.path(FIELD_CANCEL_REASON).asText(""),
        JsonNodes.offsetDateTimeOrNull(lastCancel.path(FIELD_CANCELED_AT)),
        lastCancel.path(FIELD_CANCEL_AMOUNT).isNumber()
            ? lastCancel.path(FIELD_CANCEL_AMOUNT).asLong()
            : null,
        lastCancel.path(FIELD_TAX_FREE_AMOUNT).isNumber()
            ? lastCancel.path(FIELD_TAX_FREE_AMOUNT).asLong()
            : null,
        lastCancel.path(FIELD_CANCEL_STATUS).asText(""));
  }
}
