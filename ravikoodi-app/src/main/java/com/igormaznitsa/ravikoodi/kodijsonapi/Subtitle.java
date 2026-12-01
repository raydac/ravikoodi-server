package com.igormaznitsa.ravikoodi.kodijsonapi;

import java.util.Objects;
import lombok.Data;

@Data
public class Subtitle implements Comparable<Subtitle> {

  private final long index;
  private final String language;
  private final String name;

  @Override
  public boolean equals(final Object o) {
    if (o == this) {
      return true;
    }

    if (o instanceof Subtitle) {
      return this.index == ((Subtitle) o).index;
    }

    return false;
  }

  @Override
  public int hashCode() {
    int hash = 7;
    hash = 83 * hash + Long.hashCode(this.index);
    return hash;
  }

  @Override
  public String toString() {
    return Objects.toString(this.language, "") + " (" + Objects.toString(this.name, "") + ')';
  }

  @Override
  public int compareTo(final Subtitle o) {
    return Long.compare(this.index, o.index);
  }

}
