package io.github.brenoepics.core;

import com.eu.habbo.Emulator;
import com.eu.habbo.habbohotel.users.Habbo;
import io.github.brenoepics.MentionExtractor;
import io.github.brenoepics.core.modes.MentionEveryone;
import io.github.brenoepics.core.modes.MentionFriends;
import io.github.brenoepics.core.modes.MentionHere;
import io.github.brenoepics.core.modes.MentionRoom;
import io.github.brenoepics.core.modes.MentionUser;
import io.github.brenoepics.core.types.HandleResult;
import io.github.brenoepics.core.types.IMention;
import io.github.brenoepics.core.types.exception.ExceptionHandler;
import io.github.brenoepics.core.types.exception.MentionException;
import io.github.brenoepics.logging.Message;
import io.github.brenoepics.utils.Functions;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.Generated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MentionManager {
   @Generated
   private static final Logger log = LoggerFactory.getLogger(MentionManager.class);
   private final LinkedHashMap<String, IMention> mentionModes;
   private final MentionExtractor extract;
   private final List<Message> messages;

   public MentionManager(List<Message> messages) {
      this.messages = messages;
      this.mentionModes = new LinkedHashMap<>();
      this.extract = Functions.buildPattern();
      this.mentionModes.put("everyone", new MentionEveryone("acc_mention_everyone", "everyone"));
      this.mentionModes.put("here", new MentionHere("acc_mention_here", "here"));
      this.mentionModes.put("room", new MentionRoom("acc_mention_room", "room"));
      this.mentionModes.put("friends", new MentionFriends("acc_mention_friends", Variables.FRIENDS_PREFIX));
      this.mentionModes.put("user", new MentionUser("acc_mention", "user"));
      log.info("[MentionPlugin] successfully loaded with {} modes!", this.mentionModes.size());
   }

   public boolean handle(Habbo sender, String message) {
      Set<String> mentioned = this.extract.fromString(message);
      if (mentioned.isEmpty()) {
         return false;
      }

      HandleResult result = new HandleResult(false, false);

      for (String mention : mentioned) {
         HandleResult mentionResult = this.handleMention(sender, mention, message);
         if (!mentionResult.getError().isEmpty()) {
            sender.whisper(mentionResult.getError());
         }

         if (mentionResult.isHandle()) {
            result.setHandle(true);
         }

         if (mentionResult.isDelete()) {
            result.setDelete(true);
         }
      }

      return result.isDelete();
   }

   private HandleResult handleMention(Habbo sender, String mention, String message) {
      HandleResult result = new HandleResult(false, false);
      Optional<IMention> mode = this.resolveMode(sender, mention, result);
      if (!mode.isPresent()) {
         return result;
      }

      this.tryHandle(sender, message, mode.get(), mention, result);
      return result;
   }

   private Optional<IMention> resolveMode(Habbo sender, String mention, HandleResult result) {
      Optional<IMention> specialMode = this.getSpecialMode(mention);
      if (specialMode.isPresent()) {
         IMention mode = specialMode.get();
         if (sender.hasPermission(mode.getPermission(), mode.allowRoomOwner())) {
            return specialMode;
         }

         if (Emulator.getConfig().getBoolean("commands.cmd_mention.message_error.delete")) {
            result.setDelete(true);
         }

         result.setError(Emulator.getTexts().getValue("commands.error.cmd_mention.no_permission").replace("%var%", mention));
         return Optional.empty();
      } else {
         IMention userMode = this.mentionModes.get("user");
         return userMode != null && sender.hasPermission(userMode.getPermission(), userMode.allowRoomOwner()) ? Optional.of(userMode) : Optional.empty();
      }
   }

   private Optional<IMention> getSpecialMode(String mention) {
      return this.mentionModes
         .values()
         .stream()
         .filter(mode -> !"user".equalsIgnoreCase(mode.getPrefix()))
         .filter(mode -> mode.getPrefix().equalsIgnoreCase(mention))
         .findFirst();
   }

   private void tryHandle(Habbo sender, String message, IMention mode, String mention, HandleResult result) {
      try {
         HandleResult res = this.executeMention(sender, message, mode, mention);
         if (res.isHandle()) {
            result.setHandle(true);
            if (res.isDelete()) {
               result.setDelete(true);
            }
         }
      } catch (MentionException e) {
         if (Emulator.getConfig().getBoolean("commands.cmd_mention.message_error.delete")) {
            result.setDelete(true);
         }

         result.setError(ExceptionHandler.handle(e));
      }
   }

   private HandleResult executeMention(Habbo sender, String message, IMention mode, String receiver) throws MentionException {
      boolean delete = false;
      boolean handle = false;
      if (mode.execute(sender, receiver, message)) {
         delete = this.handleSuccess(sender, mode, receiver, message);
         handle = true;
      }

      return new HandleResult(delete, handle);
   }

   private boolean handleSuccess(Habbo sender, IMention mode, String receiver, String message) {
      int timeout = Emulator.getConfig().getInt("mentionplugin.timeout_" + mode.getPrefix(), 20);
      mode.getTimer().ofUser(sender, timeout);
      this.addMessage(new Message(sender.getHabboInfo().getId(), receiver, message));
      sender.whisper(Emulator.getTexts().getValue("commands.cmd_mention.message.sent"));
      return Emulator.getConfig().getBoolean("commands.cmd_mention.message_success.delete");
   }

   public void disposeMessages() {
      this.messages.clear();
   }

   public void addMessage(Message message) {
      this.messages.add(message);
   }

   @Generated
   public List<Message> getMessages() {
      return this.messages;
   }
}
