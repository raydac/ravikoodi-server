package com.igormaznitsa.ravikoodi.kodijsonapi;

import static java.time.temporal.ChronoUnit.MILLIS;

import java.time.Duration;
import java.util.Locale;
import lombok.Data;

@Data
public class Time {
  private final int hours;
  private final int minutes;
  private final int seconds;
  private final int milliseconds;

  public static String formatDuration(final Duration duration, final boolean includeMilliseconds) {
    final long hours = duration.toHours();
    final long minutes = duration.toMinutesPart();
    final long seconds = duration.toSecondsPart();
    if (includeMilliseconds) {
      return String.format(Locale.ROOT, "%02d:%02d:%02d.%03d", hours, minutes, seconds,
          duration.toMillisPart());
    }
    return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
  }

  public static Time zero() {
    return new Time(0, 0, 0, 0);
  }

  public boolean isZero() {
    return this.hours == 0 && this.minutes == 0 && this.seconds == 0 && this.milliseconds == 0;
  }

  @Override
  public String toString() {
    return formatDuration(this.asDuration(), true);
  }

  public Duration asDuration() {
    return Duration.ofHours(this.hours).plusMinutes(this.minutes).plusSeconds(this.seconds)
        .plus(this.milliseconds, MILLIS);
  }
}
