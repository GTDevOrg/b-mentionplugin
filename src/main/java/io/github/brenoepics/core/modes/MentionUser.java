package io.github.brenoepics.core.modes;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.rooms.RoomChatMessageBubbles;
import com.eu.habbo.habbohotel.users.Habbo;
import com.eu.habbo.messages.outgoing.generic.alerts.BubbleAlertComposer;
import gnu.trove.map.hash.THashMap;
import io.github.brenoepics.core.Variables;
import io.github.brenoepics.core.types.IMention;
import io.github.brenoepics.core.types.exception.MentionException;
import io.github.brenoepics.core.types.exception.MentionExceptionCause;
import io.github.brenoepics.core.types.timeout.MentionTimeout;
import io.github.brenoepics.core.types.timeout.Timeout;
import io.github.brenoepics.utils.Functions;

public class MentionUser implements IMention {
   private final MentionTimeout timer;
   private final String prefix;
   private final String permission;

   public MentionUser(String permission, String prefix) {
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
   public boolean execute(Habbo sender, String receiver, String message) throws MentionException {
      Habbo habbo = Emulator.getGameEnvironment().getHabboManager().getHabbo(receiver);
      Timeout canMention = this.timer.canMention(sender.getHabboInfo().getId());
      isBroken(sender, canMention, habbo);
      if (Variables.SANITIZE) {
         message = Functions.sanitize(message);
      }

      THashMap<String, String> mentionPayload = Functions.mentionAlert(sender, message, canFollow());
      String formattedMessage = getReplacedMessage(sender, message);
      THashMap<String, String> bubblePayload = Functions.bubbleAlert(sender, formattedMessage, getLook(sender), canFollow());
      sendMention(habbo, mentionPayload, bubblePayload, formattedMessage);
      return true;
   }

   private static void sendMention(Habbo habbo, THashMap<String, String> mentionPayload, THashMap<String, String> bubblePayload, String formattedMessage) {
      sendMentionPayload(habbo, mentionPayload);
      switch (Variables.MENTION_MODE) {
         case 1:
            sendMentionBubble(habbo, bubblePayload);
            break;
         case 2:
            sendMentionWhisper(habbo, formattedMessage);
            break;
         case 3:
            sendMentionBubble(habbo, bubblePayload);
            sendMentionWhisper(habbo, formattedMessage);
      }
   }

   private static void sendMentionPayload(Habbo habbo, THashMap<String, String> mentionPayload) {
      habbo.getClient().sendResponse(new BubbleAlertComposer("mention", mentionPayload));
   }

   private static void sendMentionWhisper(Habbo habbo, String formattedMessage) {
      habbo.whisper(formattedMessage, RoomChatMessageBubbles.ALERT);
   }

   private static void sendMentionBubble(Habbo habbo, THashMap<String, String> bubblePayload) {
      habbo.getClient().sendResponse(new BubbleAlertComposer("mention", bubblePayload));
   }

   private static boolean canFollow() {
      return Emulator.getConfig().getBoolean("commands.cmd_mention.follow.enabled", true);
   }

   private static String getLook(Habbo sender) {
      return Emulator.getConfig()
         .getValue("commands.cmd_mention.look")
         .replace("%LOOK%", sender.getHabboInfo().getLook())
         .replace("%look%", sender.getHabboInfo().getLook());
   }

   private static String getReplacedMessage(Habbo sender, String message) {
      return Emulator.getTexts()
         .getValue("commands.cmd_mention.message")
         .replace("%MESSAGE%", message)
         .replace("%SENDER%", sender.getHabboInfo().getUsername());
   }

   private static void isBroken(Habbo sender, Timeout canMention, Habbo habbo) throws MentionException {
      if (canMention != null) {
         throw new MentionException("CANT_MENTION", getExceptionCause(canMention));
      } else if (habbo == null) {
         throw new MentionException("USER_NOT_FOUND");
      } else if (habbo == sender) {
         throw new MentionException("SELF_MENTION");
      } else if ((Boolean)habbo.getHabboStats().cache.get("blockmention") || habbo.getHabboStats().userIgnored(sender.getHabboInfo().getId())) {
         throw new MentionException("USER_MENTION_BLOCKED", new MentionExceptionCause(habbo.getHabboInfo().getUsername()));
      }
   }

   private static MentionExceptionCause getExceptionCause(Timeout canMention) {
      return new MentionExceptionCause(String.valueOf(canMention.getFinish().minusMillis(System.currentTimeMillis()).getEpochSecond()));
   }
}
