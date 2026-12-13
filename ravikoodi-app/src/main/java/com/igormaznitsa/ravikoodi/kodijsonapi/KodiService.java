package com.igormaznitsa.ravikoodi.kodijsonapi;

import static com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES;
import static com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES;
import static com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.ConstructorDetector;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.googlecode.jsonrpc4j.JsonRpcClientException;
import com.googlecode.jsonrpc4j.JsonRpcHttpClient;
import com.igormaznitsa.ravikoodi.KodiAddress;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KodiService {

  private static final Logger LOGGER = LoggerFactory.getLogger(KodiService.class);
  private static final ObjectMapper MAPPER = JsonMapper.builder()
      .addModule(new ParameterNamesModule())
      .constructorDetector(ConstructorDetector.USE_PROPERTIES_BASED)
      .disable(FAIL_ON_UNKNOWN_PROPERTIES)
      .disable(FAIL_ON_MISSING_CREATOR_PROPERTIES)
      .disable(FAIL_ON_NULL_FOR_PRIMITIVES)
      .build();
  private final KodiAddress address;
  private final Duration requestTimeout;
  private final URL url;

  public KodiService(final KodiAddress address, final Duration requestTimeout)
      throws MalformedURLException {
    this.requestTimeout = requestTimeout;
    this.address = address;
    this.url = new URL((address.isUseSsl() ? "https://" : "http://") + address.getHost() + ':' +
        address.getPort() + "/jsonrpc");
  }

  static ObjectMapper mapper() {
    return MAPPER;
  }

  public PlaylistProperties getPlaylistProperties(final Playlist playlist,
                                                  final String... properties) throws Throwable {
    final PlaylistPropertiesRequest request = new PlaylistPropertiesRequest(playlist, properties);
    return makeJsonRpcClient().invoke("Playlist.GetProperties", request, PlaylistProperties.class);
  }

  public ApplicationProperties getAllApplicationProperties() throws Throwable {
    return makeJsonRpcClient().invoke("Application.GetProperties",
        new ApplicationPropertiesReq(ApplicationProperties.getAllNames()),
        ApplicationProperties.class);
  }

  public ApplicationProperties getApplicationProperties(final String... properties)
      throws Throwable {
    return makeJsonRpcClient().invoke("Application.GetProperties",
        new ApplicationPropertiesReq(properties), ApplicationProperties.class);
  }

  public PlayerProperties getAllPlayerProperties(final ActivePlayerInfo player) throws Throwable {
    final PlayerPropertiesRequest request =
        new PlayerPropertiesRequest(player, PlayerProperties.ALL_NAMES);
    return makeJsonRpcClient().invoke("Player.GetProperties", request, PlayerProperties.class);
  }

  public PlayerProperties getPlayerProperties(final ActivePlayerInfo player,
                                              final String... playerProperties) throws Throwable {
    final PlayerPropertiesRequest request = new PlayerPropertiesRequest(player, playerProperties);
    return makeJsonRpcClient().invoke("Player.GetProperties", request, PlayerProperties.class);
  }

  private static boolean isSeekPayloadFormatError(final JsonRpcClientException ex) {
    final int code = ex.getCode();
    return code == -32600 || code == -32602;
  }

  public PlayerSeekResult doPlayerSeekPercentage(final ActivePlayerInfo player,
                                                 final double percentage) throws Throwable {
    try {
      return makeJsonRpcClient().invoke("Player.Seek",
          new PlayerSeekPercentageReq(player, percentage), PlayerSeekResult.class);
    } catch (JsonRpcClientException ex) {
      if (!isSeekPayloadFormatError(ex)) {
        throw ex;
      }
      LOGGER.info("Trying legacy API request format for Player.Seek as fallback");
      return makeJsonRpcClient().invoke("Player.Seek",
          new PlayerSeekPercentageReqLegacy(player, percentage), PlayerSeekResult.class);
    }
  }

  public ActivePlayerInfo[] getActivePlayers() throws Throwable {
    return makeJsonRpcClient().invoke("Player.GetActivePlayers", null, ActivePlayerInfo[].class);
  }

  public String clearPlaylist(final Playlist playlist) throws Throwable {
    return makeJsonRpcClient().invoke("Playlist.Clear", new PlaylistReq(playlist), String.class);
  }

  public String addPlaylistItem(final Playlist playlist, final PlaylistFileItem item)
      throws Throwable {
    return makeJsonRpcClient().invoke("Playlist.Add", new PlaylistAddFileReq(playlist, item),
        String.class);
  }

  public long setApplicationVolume(final long volume) throws Throwable {
    final Volume volumeObj = new Volume();
    volumeObj.setVolume(volume);
    return makeJsonRpcClient().invoke("Application.SetVolume", volumeObj, long.class);
  }

  public boolean setApplicationMute(final boolean mute) throws Throwable {
    final Mute muteObj = new Mute();
    muteObj.setMute(mute);
    return makeJsonRpcClient().invoke("Application.SetMute", muteObj, boolean.class);
  }

  public String sendInputExecuteAction(final ExecuteAction action) throws Throwable {
    return makeJsonRpcClient().invoke("Input.ExecuteAction", new InputExecuteAction(action),
        String.class);
  }

  public String sendControlEvent(final Control event, final Object... args) throws Throwable {
    return switch (event) {
      case SELECT -> makeJsonRpcClient().invoke("Input.Select", new Empty(), String.class);
      case BACK -> makeJsonRpcClient().invoke("Input.Back", new Empty(), String.class);
      case CONTEXT_MENU ->
          makeJsonRpcClient().invoke("Input.ContextMenu", new Empty(), String.class);
      case DOWN -> makeJsonRpcClient().invoke("Input.Down", new Empty(), String.class);
      case LEFT -> makeJsonRpcClient().invoke("Input.Left", new Empty(), String.class);
      case RIGHT -> makeJsonRpcClient().invoke("Input.Right", new Empty(), String.class);
      case UP -> makeJsonRpcClient().invoke("Input.Up", new Empty(), String.class);
      case HOME -> makeJsonRpcClient().invoke("Input.Home", new Empty(), String.class);
      case SEND_TEXT -> makeJsonRpcClient().invoke("Input.SendText",
          new Text(args.length > 0 ? String.valueOf(args[0]) : ""), String.class);
    };
  }

  public boolean rebootSystemIfPermitted() throws Throwable {
    final JsonRpcHttpClient client = makeJsonRpcClient();
    if (!this.canInvokeSystemPower(client, "canreboot")) {
      return false;
    }
    client.invoke("System.Reboot", new Empty(), String.class);
    return true;
  }

  public boolean shutdownSystemIfPermitted() throws Throwable {
    final JsonRpcHttpClient client = makeJsonRpcClient();
    if (!this.canInvokeSystemPower(client, "canshutdown")) {
      return false;
    }
    client.invoke("System.Shutdown", new Empty(), String.class);
    return true;
  }

  public String doSystemShutdown() throws Throwable {
    return makeJsonRpcClient().invoke("System.Shutdown", new Empty(), String.class);
  }

  private boolean canInvokeSystemPower(final JsonRpcHttpClient client,
                                       final String capability) throws Throwable {
    if (!this.hasJsonRpcControlPower(client)) {
      return false;
    }
    final ApplicationProperties properties =
        client.invoke("System.GetProperties", new ApplicationPropertiesReq(capability),
            ApplicationProperties.class);
    return properties.getExtraProperties().containsKey(capability) &&
        Boolean.parseBoolean(String.valueOf(properties.getExtraProperties().get(capability)));
  }

  private boolean hasJsonRpcControlPower(final JsonRpcHttpClient client) {
    try {
      final JsonRpcPermissions permissions =
          client.invoke("JSONRPC.Permission", new Empty(), JsonRpcPermissions.class);
      return permissions.canControlPower();
    } catch (Throwable ex) {
      LOGGER.warn("Can't read JSON-RPC power permission", ex);
      return false;
    }
  }

  public String setPlayerAudiostream(final ActivePlayerInfo player, final AudioStream stream)
      throws Throwable {
    return makeJsonRpcClient().invoke("Player.SetAudioStream",
        new PlayerAudioStreamReq(player, stream), String.class);
  }

  public String setPlayerSubtitle(final ActivePlayerInfo player, final Subtitle subtitle,
                                  final boolean enable) throws Throwable {
    return makeJsonRpcClient().invoke("Player.SetSubtitle",
        new PlayerSubtitleReq(player, subtitle, enable), String.class);
  }

  public PlaylistItems getPlaylistItems(final Playlist playlist) throws Throwable {
    return makeJsonRpcClient().invoke("Playlist.GetItems", new PlaylistReq(playlist),
        PlaylistItems.class);
  }

  public PlayerSpeed setPlayerSpeed(final ActivePlayerInfo player, final long speed)
      throws Throwable {
    return makeJsonRpcClient().invoke("Player.SetSpeed", new PlayerSpeedReq(player, speed),
        PlayerSpeed.class);
  }

  public PlayerSpeed setPlayerSpeed(final ActivePlayerInfo player,
                                    final PlayerSpeedIncDecReq.Direction direction)
      throws Throwable {
    return makeJsonRpcClient().invoke("Player.SetSpeed",
        new PlayerSpeedIncDecReq(player, direction), PlayerSpeed.class);
  }

  public String doPlayerStop(final ActivePlayerInfo player) throws Throwable {
    return makeJsonRpcClient().invoke("Player.Stop", new PlayerIdReq(player), String.class);
  }

  public String doPlayerRepeat(final ActivePlayerInfo player, final String state) throws Throwable {
    return makeJsonRpcClient().invoke("Player.SetRepeat", new PlayerRepeatReq(player, state),
        String.class);
  }

  @SafeVarargs
  public final String doPlayerOpenFile(final String filePath, final Map<String, ?>... options)
      throws Throwable {
    try {
      final Map<String, ?> collectedOptions =
          Arrays.stream(options).flatMap(x -> x.entrySet().stream()).collect(Collectors.toMap(
              Map.Entry::getKey, Map.Entry::getValue));
      return makeJsonRpcClient().invoke("Player.Open",
          new PlayerOpenFilePathReq(filePath, collectedOptions), String.class);
    } catch (Exception e) {
      if (e.getMessage().contains("no response body")) {
        LOGGER.warn("Can't get response body");
        return "OK";
      } else {
        LOGGER.error("Error during Player.Open", e);
        throw e;
      }
    }
  }

  @SafeVarargs
  public final String doPlayerOpenPlaylist(final Playlist playlist,
                                           final Map<String, ?>... options) throws Throwable {
    try {
      final Map<String, ?> collectedOptions =
          Arrays.stream(options).flatMap(x -> x.entrySet().stream()).collect(Collectors.toMap(
              Map.Entry::getKey, Map.Entry::getValue));
      return makeJsonRpcClient().invoke("Player.Open",
          new PlayerOpenPlaylistReq(playlist, collectedOptions), String.class);
    } catch (Exception e) {
      if (e.getMessage().contains("no response body")) {
        LOGGER.warn("Can't get response body for play list open");
        return "OK";
      } else {
        LOGGER.error("Error during Player.Open", e);
        throw e;
      }
    }
  }

  public PlayerSpeed doPlayerStartPause(final ActivePlayerInfo player) throws Throwable {
    return makeJsonRpcClient().invoke("Player.PlayPause", new PlayerIdReq(player),
        PlayerSpeed.class);
  }

  public PlayerItem getPlayerItem(final ActivePlayerInfo player) throws Throwable {
    return makeJsonRpcClient().invoke("Player.GetItem",
        new PlayerItemReq(player, PlayerItem.ALL_NAMES), PlayerItem.class);
  }

  public Playlist[] getPlaylists() throws Throwable {
    return makeJsonRpcClient().invoke("Playlist.GetPlaylists", null, Playlist[].class);
  }

  private JsonRpcHttpClient makeJsonRpcClient() {
    final Map<String, String> headers = new HashMap<>();
    if (this.address.getName() != null && this.address.getPassword() != null) {
      headers.put("Authorization", "Basic " + Base64.getEncoder()
          .encodeToString((this.address.getName() + ":" + this.address.getPassword()).getBytes(
              StandardCharsets.US_ASCII)));
    }

    final JsonRpcHttpClient result = new JsonRpcHttpClient(MAPPER, this.url, headers);
    result.setReadTimeoutMillis((int) this.requestTimeout.toMillis());
    result.setConnectionTimeoutMillis((int) this.requestTimeout.toMillis());

    return result;
  }

  public enum Control {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    SELECT,
    HOME,
    SEND_TEXT,
    BACK,
    CONTEXT_MENU
  }

  private static final class PlaylistReq {

    @JsonProperty("playlistid")
    final long playlistid;

    public PlaylistReq(final Playlist playlist) {
      this.playlistid = playlist.getPlaylistid();
    }
  }
}
