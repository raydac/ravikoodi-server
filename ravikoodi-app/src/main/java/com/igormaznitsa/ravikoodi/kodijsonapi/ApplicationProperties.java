package com.igormaznitsa.ravikoodi.kodijsonapi;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.Map;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApplicationProperties {

  private static final String[] ALL_NAMES = {"name", "muted", "volume", "version", "language"};
  private final Map<String, Object> extraProperties = new HashMap<>();
  private String name;
  private Boolean muted;
  private Long volume;
  private ApplicationVersion version;

  public static String[] getAllNames() {
    return ALL_NAMES.clone();
  }

  @JsonAnySetter
  public void addExtraProperty(String key, Object value) {
    this.extraProperties.put(key, value);
  }

  public <T> T getExtra(String key, Class<T> type) {
    return type.cast(extraProperties.get(key));
  }
}
