package com.example.sportnearby;

enum BookingStatus {
  WAITING("На рассмотрении", 0),
  PARTIAL("Подтверждено 1 из 2", 1),
  CONFIRMED("Подтверждена", 2),
  REJECTED("Отклонена", 3),
  CANCELLED("Отменена", 4),
  EXPIRED("Срок истёк", 4),
  FINISHED("Время прошло", 4);

  final String title;
  final int tone;

  BookingStatus(String title, int tone) {
    this.title = title;
    this.tone = tone;
  }

  String title(boolean solo) {
    return solo && this == CONFIRMED ? "В расписании" : title;
  }

  static BookingStatus session(
      boolean needsVenue,
      boolean solo,
      boolean trainer,
      boolean venue,
      boolean rejected,
      boolean cancelled,
      long start,
      long now) {
    boolean ready = solo || trainer;
    // Open-access sites never cast a vote. There is no partially confirmed outdoor session.
    return resolve(ready, needsVenue ? venue : ready, rejected, cancelled, start, now);
  }

  static BookingStatus resolve(
      boolean trainer, boolean venue, boolean rejected, boolean cancelled, long start, long now) {
    if (cancelled) return CANCELLED;
    if (rejected) return REJECTED;
    if (trainer && venue) return start > 0 && now >= start + 3600000L ? FINISHED : CONFIRMED;
    if (start > 0 && now >= start) return EXPIRED;
    return trainer || venue ? PARTIAL : WAITING;
  }

  boolean active() {
    return this == WAITING || this == PARTIAL || this == CONFIRMED;
  }
}
