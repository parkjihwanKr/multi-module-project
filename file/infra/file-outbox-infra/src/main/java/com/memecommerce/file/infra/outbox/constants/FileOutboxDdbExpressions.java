package com.memecommerce.file.infra.outbox.constants;

import com.memecommerce.file.infra.ddb.schema.FileOutboxDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class FileOutboxDdbExpressions {

  private FileOutboxDdbExpressions() {}

  public static String conditionAttributeNotExistsId() {
    return "attribute_not_exists(" + FileOutboxDdbTokens.NAME_ID + ")";
  }

  public static String conditionPendingOrFailed() {
    return "("
        + FileOutboxDdbTokens.NAME_STATUS
        + " = "
        + FileOutboxDdbTokens.VALUE_PENDING
        + " OR "
        + FileOutboxDdbTokens.NAME_STATUS
        + " = "
        + FileOutboxDdbTokens.VALUE_FAILED
        + ")";
  }

  public static String conditionProcessing() {
    return FileOutboxDdbTokens.NAME_STATUS
        + " = "
        + FileOutboxDdbTokens.VALUE_PROCESSING;
  }

  public static String updateStatus() {
    return "SET "
        + FileOutboxDdbTokens.NAME_STATUS
        + " = "
        + FileOutboxDdbTokens.VALUE_NEW;
  }

  public static String updateFailedAndBackoff() {
    return "SET "
        + FileOutboxDdbTokens.NAME_STATUS
        + " = "
        + FileOutboxDdbTokens.VALUE_FAILED
        + ", "
        + FileOutboxDdbTokens.NAME_ATTEMPTS
        + " = "
        + FileOutboxDdbTokens.VALUE_ATTEMPTS
        + ", "
        + FileOutboxDdbTokens.NAME_NEXT_RETRY_AT
        + " = "
        + FileOutboxDdbTokens.VALUE_NEXT_RETRY_AT
        + ", "
        + FileOutboxDdbTokens.NAME_LAST_ERROR_MESSAGE
        + " = "
        + FileOutboxDdbTokens.VALUE_LAST_ERROR_MESSAGE;
  }

  public static String updateFailed() {
    return "SET "
        + FileOutboxDdbTokens.NAME_STATUS
        + " = "
        + FileOutboxDdbTokens.VALUE_FAILED
        + ", "
        + FileOutboxDdbTokens.NAME_ATTEMPTS
        + " = "
        + FileOutboxDdbTokens.VALUE_ATTEMPTS
        + ", "
        + FileOutboxDdbTokens.NAME_LAST_ERROR_MESSAGE
        + " = "
        + FileOutboxDdbTokens.VALUE_LAST_ERROR_MESSAGE;
  }

  public static String filterClaimableByNow() {
    return "("
        + FileOutboxDdbTokens.NAME_STATUS
        + " = "
        + FileOutboxDdbTokens.VALUE_PENDING
        + " OR "
        + FileOutboxDdbTokens.NAME_STATUS
        + " = "
        + FileOutboxDdbTokens.VALUE_FAILED
        + ") AND (attribute_not_exists("
        + FileOutboxDdbTokens.NAME_NEXT_RETRY_AT
        + ") OR "
        + FileOutboxDdbTokens.NAME_NEXT_RETRY_AT
        + " <= "
        + FileOutboxDdbTokens.VALUE_NOW
        + ")";
  }

  public static Map<String, String> namesForId() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileOutboxDdbTokens.NAME_ID, FileOutboxDdbSchema.FIELD_ID);
    return names;
  }

  public static Map<String, String> namesForStatus() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileOutboxDdbTokens.NAME_STATUS, FileOutboxDdbSchema.FIELD_STATUS);
    return names;
  }

  public static Map<String, String> namesForFailedAndBackoff() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileOutboxDdbTokens.NAME_STATUS, FileOutboxDdbSchema.FIELD_STATUS);
    names.put(FileOutboxDdbTokens.NAME_ATTEMPTS, FileOutboxDdbSchema.FIELD_ATTEMPTS);
    names.put(FileOutboxDdbTokens.NAME_NEXT_RETRY_AT, FileOutboxDdbSchema.FIELD_NEXT_RETRY_AT);
    names.put(
        FileOutboxDdbTokens.NAME_LAST_ERROR_MESSAGE,
        FileOutboxDdbSchema.FIELD_LAST_ERROR_MESSAGE);
    return names;
  }

  public static Map<String, String> namesForFailed() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileOutboxDdbTokens.NAME_STATUS, FileOutboxDdbSchema.FIELD_STATUS);
    names.put(FileOutboxDdbTokens.NAME_ATTEMPTS, FileOutboxDdbSchema.FIELD_ATTEMPTS);
    names.put(
        FileOutboxDdbTokens.NAME_LAST_ERROR_MESSAGE,
        FileOutboxDdbSchema.FIELD_LAST_ERROR_MESSAGE);
    return names;
  }

  public static Map<String, String> namesForClaimableScan() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileOutboxDdbTokens.NAME_STATUS, FileOutboxDdbSchema.FIELD_STATUS);
    names.put(FileOutboxDdbTokens.NAME_NEXT_RETRY_AT, FileOutboxDdbSchema.FIELD_NEXT_RETRY_AT);
    return names;
  }

  public static String valueNew() {
    return FileOutboxDdbTokens.VALUE_NEW;
  }

  public static String valuePending() {
    return FileOutboxDdbTokens.VALUE_PENDING;
  }

  public static String valueProcessing() {
    return FileOutboxDdbTokens.VALUE_PROCESSING;
  }

  public static String valueFailed() {
    return FileOutboxDdbTokens.VALUE_FAILED;
  }

  public static String valueAttempts() {
    return FileOutboxDdbTokens.VALUE_ATTEMPTS;
  }

  public static String valueNextRetryAt() {
    return FileOutboxDdbTokens.VALUE_NEXT_RETRY_AT;
  }

  public static String valueLastErrorMessage() {
    return FileOutboxDdbTokens.VALUE_LAST_ERROR_MESSAGE;
  }

  public static String valueNow() {
    return FileOutboxDdbTokens.VALUE_NOW;
  }
}
