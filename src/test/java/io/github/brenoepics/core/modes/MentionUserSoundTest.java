package io.github.brenoepics.core.modes;

import static org.junit.jupiter.api.Assertions.*;

import gnu.trove.map.hash.THashMap;
import org.junit.jupiter.api.Test;

class MentionUserSoundTest {
  private static THashMap<String, String> alert() {
    THashMap<String, String> m = new THashMap<>();
    m.put("display", "BUBBLE");
    m.put("image", "img");
    m.put("message", "Alex said: @Sam hi");
    m.put("linkUrl", "event:navigator/goto/1");
    return m;
  }

  @Test
  void addsSoundForDifferentUser() {
    THashMap<String, String> a = alert();
    THashMap<String, String> r = MentionUser.withSound(a, 1, 2, "mention");
    assertEquals("mention", r.get("sound"));
    assertEquals("Alex said: @Sam hi", r.get("message"));
    assertEquals("BUBBLE", r.get("display"));
    assertFalse(a.containsKey("sound"), "original alert (used for whisper) must stay unchanged");
  }

  @Test
  void noSoundWhenBlankOrMissing() {
    assertFalse(MentionUser.withSound(alert(), 1, 2, "").containsKey("sound"));
    assertFalse(MentionUser.withSound(alert(), 1, 2, "  ").containsKey("sound"));
    assertFalse(MentionUser.withSound(alert(), 1, 2, null).containsKey("sound"));
  }

  @Test
  void noSoundForSelfMention() {
    assertFalse(MentionUser.withSound(alert(), 5, 5, "mention").containsKey("sound"));
  }
}
