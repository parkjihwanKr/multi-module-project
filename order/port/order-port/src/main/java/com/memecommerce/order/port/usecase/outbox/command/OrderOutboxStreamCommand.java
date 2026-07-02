package com.memecommerce.order.port.usecase.outbox.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.Getter;
@Getter
public final class OrderOutboxStreamCommand {

  private final List<Record> records;

  private OrderOutboxStreamCommand(List<Record> records) {
    this.records = Collections.unmodifiableList(new ArrayList<>(records));
  }

  public static OrderOutboxStreamCommand of(List<Record> records) {
    if (records == null || records.isEmpty()) {
      return new OrderOutboxStreamCommand(List.of());
    }
    return new OrderOutboxStreamCommand(records);
  }

  public boolean isEmpty() {
    return records.isEmpty();
  }

  public static Record record(String eventName, Map<String, Object> newImage) {
    return new Record(eventName, newImage);
  }

  public static final class Record {
    private final String eventName;           // INSERT, MODIFY ...
    private final Map<String, Object> newImage;

    private Record(String eventName, Map<String, Object> newImage) {
      this.eventName = eventName;
      this.newImage = newImage == null ? Map.of() : Collections.unmodifiableMap(newImage);
    }

    public String getEventName() {
      return eventName;
    }

    public Map<String, Object> getNewImage() {
      return newImage;
    }

    @Override
    public String toString() {
      return "Record{eventName=" + eventName + ", newImage=" + newImage.keySet() + "}";
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;
      if (!(o instanceof Record)) return false;
      Record record = (Record) o;
      return Objects.equals(eventName, record.eventName)
          && Objects.equals(newImage, record.newImage);
    }

    @Override
    public int hashCode() {
      return Objects.hash(eventName, newImage);
    }
  }
}
