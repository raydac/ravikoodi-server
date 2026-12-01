package com.igormaznitsa.ravikoodi.kodijsonapi;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.Test;

public class KodiJsonBindingTest {

  @Test
  public void readsRepliesWithoutMutatingFinalFields() throws Exception {
    final PrintStream previous = System.err;
    final ByteArrayOutputStream captured = new ByteArrayOutputStream();
    System.setErr(new PrintStream(captured, true, UTF_8));
    try {
      final ActivePlayerInfo player = KodiService.mapper().readValue(
          "{\"playerid\":7,\"type\":\"video\",\"extra\":true}", ActivePlayerInfo.class);
      assertEquals(7L, player.getPlayerid());
      assertEquals("video", player.getType());

      final PlayerProperties properties = KodiService.mapper().readValue(
          "{\"speed\":1,\"time\":{\"hours\":0,\"minutes\":1,\"seconds\":2,\"milliseconds\":3}}",
          PlayerProperties.class);
      assertEquals(1L, properties.getSpeed());
      assertEquals(1, properties.getTime().getMinutes());
      assertFalse(properties.isCanseek());
      assertNull(properties.getCurrentaudiostream());

      final PlayerSpeed speed = KodiService.mapper().readValue("{\"speed\":2}", PlayerSpeed.class);
      assertEquals(2L, speed.speed);

      final ListLimitsReturned limits =
          KodiService.mapper().readValue("{\"total\":10,\"start\":1}", ListLimitsReturned.class);
      assertEquals(10L, limits.getTotal());
      assertEquals(1L, limits.getStart());
      assertEquals(-1L, limits.getEnd());

      final ListLimitsReturned bounded =
          KodiService.mapper().readValue("{\"total\":10,\"end\":4}", ListLimitsReturned.class);
      assertEquals(0L, bounded.getStart());
      assertEquals(4L, bounded.getEnd());
    } finally {
      System.setErr(previous);
    }

    assertFalse(captured.toString(UTF_8).contains("has been mutated reflectively"));
  }

  @Test
  public void readsPlayerPropertiesWhenKodiAddsOrOmitsFields() throws Exception {
    final PlayerProperties extra = KodiService.mapper().readValue("""
        {
          "speed": 1,
          "subtitleenabled": true,
          "percentage": 10,
          "unexpected": {"nested": true},
          "currentsubtitle": {
            "index": 2,
            "language": "eng",
            "name": "English",
            "isdefault": true,
            "isforced": false
          },
          "subtitles": [
            {"index": 2, "language": "eng", "name": "English", "isdefault": true},
            {"index": 3, "isdefault": false}
          ],
          "currentaudiostream": {
            "index": 1,
            "name": "Stereo",
            "isdefault": true,
            "isoriginal": true
          },
          "time": {"hours": 1, "minutes": 2, "seconds": 3, "milliseconds": 4, "extra": 9}
        }
        """, PlayerProperties.class);

    assertEquals(2L, extra.getCurrentsubtitle().getIndex());
    assertEquals("eng (English)", extra.getCurrentsubtitle().toString());
    assertEquals(" ()", extra.getSubtitles()[1].toString());
    assertEquals(1L, extra.getCurrentaudiostream().getIndex());
    assertEquals(1, extra.getTime().getHours());
    assertTrue(extra.isSubtitleenabled());

    final PlayerProperties sparse = KodiService.mapper().readValue(
        "{\"percentage\":12.5,\"currentsubtitle\":{},\"time\":null,\"speed\":null}",
        PlayerProperties.class);
    assertEquals(12.5d, sparse.getPercentage(), 0.001d);
    assertEquals(0L, sparse.getSpeed());
    assertFalse(sparse.isSubtitleenabled());
    assertNull(sparse.getTime());
    assertNull(sparse.getTotaltime());
    assertEquals(0L, sparse.getCurrentsubtitle().getIndex());
    assertNull(sparse.getCurrentsubtitle().getLanguage());

    final Time partialTime = KodiService.mapper().readValue(
        "{\"minutes\":5,\"unexpected\":true}", Time.class);
    assertEquals(0, partialTime.getHours());
    assertEquals(5, partialTime.getMinutes());
    assertEquals(0, partialTime.getMilliseconds());
  }
}
