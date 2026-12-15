package io.github.brenoepics.core.modes;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.messages.outgoing.generic.alerts.BubbleAlertComposer;
import gnu.trove.map.hash.THashMap;
import io.github.brenoepics.core.Variables;
import io.github.brenoepics.core.types.IMention;
import io.github.brenoepics.core.types.timeout.MentionTimeout;
import io.github.brenoepics.utils.Functions;

public class MentionHere implements IMention {
   private final MentionTimeout timer;
   private final String prefix;
   private final String permission;

   public MentionHere(String permission, String prefix) {
      this.permission = permission;
      this.prefix = prefix;
      this.timer = new MentionTimeout();
   }

   @Override
   public String getPrefix() {
      return this.prefix;
   }

   @Override
   public String getPermission() {
      return this.permission;
   }

   @Override
   public boolean allowRoomOwner() {
      return false;
   }

   @Override
   public MentionTimeout getTimer() {
      return this.timer;
   }

   @Override
   public boolean execute(Habbo sender, String receiver, String message) {
      if (!receiver.equalsIgnoreCase("here")) {
         return false;
      }

      if (Variables.SANITIZE) {
         message = Functions.sanitize(message);
      }

      THashMap<String, String> mentionPayload = Functions.mentionAlert(sender, message, isFollowEnabled());
      String formattedMessage = getReplacedMessage(sender, message);
      THashMap<String, String> bubblePayload = Functions.bubbleAlert(sender, formattedMessage, getReplaceLook(sender), isFollowEnabled());
      sendMention(mentionPayload, bubblePayload, formattedMessage);
      return true;
   }

   private static void sendMention(THashMap<String, String> mentionPayload, THashMap<String, String> bubblePayload, String formattedMessage) {
      for (Habbo habbo : Emulator.getGameEnvironment().getHabboManager().getOnlineHabbos().values()) {
         if (habbo != null && !isBlocked(habbo) && habbo.getRoomUnit() != null && !habbo.getRoomUnit().isIdle()) {
            habbo.getClient().sendResponse(new BubbleAlertComposer("mention", mentionPayload));
            switch (Variables.EVERYONE_MODE) {
               case 1:
                  habbo.getClient().sendResponse(new BubbleAlertComposer("mention", bubblePayload));
                  break;
               case 2:
                  habbo.whisper(formattedMessage, RoomChatMessageBubbles.ALERT);
                  break;
               case 3:
                  habbo.getClient().sendResponse(new BubbleAlertComposer("mention", bubblePayload));
                  habbo.whisper(formattedMessage, RoomChatMessageBubbles.ALERT);
            }
         }
      }
   }

   private static boolean isBlocked(Habbo habbo) {
      return (Boolean)habbo.getHabboStats().cache.getOrDefault("blockmention", false);
   }

   private static boolean isFollowEnabled() {
      return Emulator.getConfig().getBoolean("commands.cmd_mention_everyone.follow.enabled", true);
   }

   private static String getReplaceLook(Habbo sender) {
      return Emulator.getConfig()
         .getValue("commands.cmd_mention_everyone.look")
         .replace("%LOOK%", sender.getHabboInfo().getLook())
         .replace("%look%", sender.getHabboInfo().getLook());
   }

   private static String getReplacedMessage(Habbo sender, String message) {
      return Emulator.getTexts()
         .getValue("commands.cmd_mention_everyone.message")
         .replace("%MESSAGE%", message)
         .replace("%SENDER%", sender.getHabboInfo().getUsername());
   }
}
