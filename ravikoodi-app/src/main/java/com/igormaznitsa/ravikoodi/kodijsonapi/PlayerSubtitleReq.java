package com.igormaznitsa.ravikoodi.kodijsonapi;

import static java.util.Objects.requireNonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
public final class PlayerSubtitleReq extends PlayerIdReq {
  private static final String SUBTITLE_ON = "on";
  private static final String SUBTITLE_OFF = "off";

  @JsonProperty(value = "subtitle")
  protected final Object subtitle;

  @JsonProperty(value = "enable")
  protected final boolean enable;

  public PlayerSubtitleReq(final ActivePlayerInfo player, final Subtitle subtitle,
                           final boolean enable) {
    super(player);
    this.subtitle = requireNonNull(subtitle, "subtitle must not be null").getIndex();
    this.enable = enable;
  }

  public PlayerSubtitleReq(final ActivePlayerInfo player, final boolean visible) {
    super(player);
    this.subtitle = visible ? SUBTITLE_ON : SUBTITLE_OFF;
    this.enable = visible;
  }
}
