package com.memecommerce.file.infra.export.constants;

import com.memecommerce.file.infra.ddb.schema.FileDdbSchema;
import java.util.LinkedHashMap;
import java.util.Map;

public final class FileDdbExpressions {

  private FileDdbExpressions() {}

  public static String keyConditionPk() {
    return FileDdbTokens.NAME_PK + " = " + FileDdbTokens.VALUE_PK;
  }

  public static String keyConditionPkAndSkBeginsWith() {
    return FileDdbTokens.NAME_PK
        + " = "
        + FileDdbTokens.VALUE_PK
        + " AND begins_with("
        + FileDdbTokens.NAME_SK
        + ", "
        + FileDdbTokens.VALUE_SK_PREFIX
        + ")";
  }

  public static String keyConditionPubId() {
    return FileDdbTokens.NAME_PUB_ID + " = " + FileDdbTokens.VALUE_PUB_ID;
  }

  public static String keyConditionProductId() {
    return FileDdbTokens.NAME_PRODUCT_ID + " = " + FileDdbTokens.VALUE_PRODUCT_ID;
  }

  public static String filterKeyBeginsWithPrefix() {
    return "begins_with("
        + FileDdbTokens.NAME_KEY
        + ", "
        + FileDdbTokens.VALUE_PREFIX
        + ")";
  }

  public static String filterKeyInFormat() {
    return FileDdbTokens.NAME_KEY + " IN (%s)";
  }

  public static Map<String, String> namesForPk() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileDdbTokens.NAME_PK, FileDdbSchema.FIELD_USER_SUB);
    return names;
  }

  public static Map<String, String> namesForPkAndSk() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileDdbTokens.NAME_PK, FileDdbSchema.FIELD_USER_SUB);
    names.put(FileDdbTokens.NAME_SK, FileDdbSchema.FIELD_FILE_ID);
    return names;
  }

  public static Map<String, String> namesForPubId() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileDdbTokens.NAME_PUB_ID, FileDdbSchema.FIELD_PUB_ID);
    return names;
  }

  public static Map<String, String> namesForPubIdAndKey() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileDdbTokens.NAME_PUB_ID, FileDdbSchema.FIELD_PUB_ID);
    names.put(FileDdbTokens.NAME_KEY, FileDdbSchema.FIELD_KEY);
    return names;
  }

  public static Map<String, String> namesForKeyFilter() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(FileDdbTokens.NAME_KEY, FileDdbSchema.FIELD_KEY);
    return names;
  }

  public static String valuePk() {
    return FileDdbTokens.VALUE_PK;
  }

  public static String valueSkPrefix() {
    return FileDdbTokens.VALUE_SK_PREFIX;
  }

  public static String valuePubId() {
    return FileDdbTokens.VALUE_PUB_ID;
  }

  public static String valuePrefix() {
    return FileDdbTokens.VALUE_PREFIX;
  }
}