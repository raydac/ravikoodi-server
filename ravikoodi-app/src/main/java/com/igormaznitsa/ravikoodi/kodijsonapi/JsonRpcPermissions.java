package com.igormaznitsa.ravikoodi.kodijsonapi;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class JsonRpcPermissions {

  @JsonProperty("controlpower")
  private final boolean controlPower;

  public boolean canControlPower() {
    return this.controlPower;
  }
}
