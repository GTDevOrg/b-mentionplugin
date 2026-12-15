package io.github.brenoepics.utils;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.rooms.Room;
import com.eu.habbo.habbohotel.users.Habbo;
import gnu.trove.map.hash.THashMap;
import io.github.brenoepics.MentionExtractor;
import io.github.brenoepics.MentionPattern;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;

public class Functions {
   public static String sanitize(String str) {
      PolicyFactory policy = new HtmlPolicyBuilder().toFactory();
      return policy.sanitize(str);
   }

   public static MentionExtractor buildPattern() {
      int maxMentions = Emulator.getConfig().getInt("mentionplugin.max_mentions", 5);
      MentionPattern mentionPattern;
      if (Emulator.getConfig().getBoolean("commands.cmd_mention_custom", false)) {
         String pattern = Emulator.getConfig().getValue("commands.cmd_mention_regex", "@(\\w+)");
         mentionPattern = new MentionPattern().customPattern(pattern);
      } else {
         mentionPattern = new MentionPattern().withSpecialChars();
      }

      return new MentionExtractor.Builder().pattern(mentionPattern).maxMentions(maxMentions).build();
   }

   public static THashMap<String, String> bubbleAlert(Habbo sender, String message, String image, boolean followEnabled) {
      THashMap<String, String> notification = new THashMap();
      notification.put("display", "BUBBLE");
      notification.put("image", image);
      notification.put("message", message);
      Room room = sender.getHabboInfo().getCurrentRoom();
      if (room != null && followEnabled) {
         notification.put("linkUrl", "event:navigator/goto/" + sender.getHabboInfo().getCurrentRoom().getId());
      }

      return notification;
   }

   public static THashMap<String, String> mentionAlert(Habbo sender, String message, boolean followEnabled) {
      THashMap<String, String> notification = new THashMap();
      notification.put("display", "MENTION");
      notification.put("username", sender.getHabboInfo().getUsername());
      notification.put("message", message);
      notification.put("timestamp", String.valueOf(Emulator.getIntUnixTimestamp()));
      notification.put("image", sender.getHabboInfo().getLook());
      notification.put("offline", "0");
      Room room = sender.getHabboInfo().getCurrentRoom();
      if (room != null && followEnabled) {
         notification.put("linkUrl", "event:navigator/goto/" + room.getId());
      }

      return notification;
   }
}
