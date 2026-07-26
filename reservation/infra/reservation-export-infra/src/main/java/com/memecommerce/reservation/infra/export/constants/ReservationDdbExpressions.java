package com.memecommerce.reservation.infra.export.constants;

import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_ORDER_ID;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_RELEASED_AT;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_STATUS;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_UPDATED_AT;
import static com.memecommerce.reservation.infra.export.constants.ReservationDdbTokens.NAME_VER;

public final class ReservationDdbExpressions {

  private ReservationDdbExpressions() {
  }

  public static final String ORDER_ID_EXISTS =
      "attribute_exists(" + NAME_ORDER_ID + ")";

  public static final String ORDER_ID_NOT_EXISTS =
      "attribute_not_exists(" + NAME_ORDER_ID + ")";

  public static final String CONDITION_HELD =
      ORDER_ID_EXISTS + " AND " + NAME_STATUS + " = :held";

  public static final String UPDATE_RELEASE =
      "SET " + NAME_STATUS + " = :released, "
          + NAME_UPDATED_AT + " = :now, "
          + NAME_RELEASED_AT + " = :now ADD " + NAME_VER + " :one";
}
