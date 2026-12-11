package com.igormaznitsa.ravikoodi.kodijsonapi;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
public class PlayerSeekPercentageReq extends PlayerIdReq {

  @JsonProperty("value")
  private final Percentage value;

  public PlayerSeekPercentageReq(final ActivePlayerInfo player, final double percentage) {
    super(player);
    this.value = new Percentage(percentage);
  }

  public Percentage getValue() {
    return this.value;
  }

  public static class Percentage {

    @JsonProperty("percentage")
    private final double percentage;

    public Percentage(final double percentage) {
      this.percentage = percentage;
    }
  }
}
