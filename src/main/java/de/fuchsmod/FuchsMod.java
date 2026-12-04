package de.fuchsmod;

import de.fuchsmod.commands.Commands;
import de.fuchsmod.commands.Debug;
import de.fuchsmod.config.FuchsModConfig;
import de.fuchsmod.config.FuchsModConfigManager;
import de.fuchsmod.events.GameEvents;
import de.fuchsmod.features.general.*;
import de.fuchsmod.features.partycommands.PartyCommandUtils;
import de.fuchsmod.features.partycommands.PartyCommands;
import de.fuchsmod.features.performance.*;
import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

public class FuchsMod implements ClientModInitializer {
	public static final String MOD_ID = "fuchs-mod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final Minecraft CLIENT = Minecraft.getInstance();
	public static final FuchsModConfig CONFIG = FuchsModConfigManager.initInstance();
	public static final KeyMapping.Category KEYMAPPING_CATEGORY = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(FuchsMod.MOD_ID, "fuchsmod_category")
	);
	public static final Supplier<MutableComponent> FUCHSMOD_CHAT_MESSAGE_PREFIX = () -> Component.empty()
			.append(Component.literal("[FuchsMod]: ").withStyle(ChatFormatting.GOLD));
	public static final Supplier<MutableComponent> FUCHSMOD_DEBUG_CHAT_MESSAGE_PREFIX = () -> Component.empty()
			.append(Component.literal("[FuchsMod Debug]: ").withStyle(ChatFormatting.GOLD));
	private static final Set<ScheduledClientMessage> scheduledClientMessages = new HashSet<>();

	@Override
	public void onInitializeClient() {
		LOGGER.info("Initializing Fuchs Mod!");
		GameEvents.register();
		TPSHud.init();
		TPSMeasurement.init();
		FPSHud.init();
		PingHud.init();
		PingMeasurement.init();
		TooltipScroll.init();
		Zoom.init();
		PartyCommandUtils.init();
		PartyCommands.init();
		ResourcePackIgnore.init();
		DeathLocationSaver.init();
		Debug.init();
		Commands.init();
		ClientTickEvents.END_CLIENT_TICK.register(_ -> handleScheduledClientMessages());
		LOGGER.debug("Initializing Fuchs Mod completed!");
	}

	public static void sendClientMessage(Component message) {
		sendClientMessage(message, false);
	}

	public static void sendClientMessage(Component message, boolean log) {
		if (log)
			LOGGER.info(message.getString());
		if (CLIENT.player != null)
			CLIENT.player.sendSystemMessage(FUCHSMOD_CHAT_MESSAGE_PREFIX.get().append(message));
	}

	public static void scheduleClientMessageToSend(Component message) {
		scheduleClientMessageToSend(message, false, 0);
	}

	public static void scheduleClientMessageToSend(Component message, long time) {
		scheduleClientMessageToSend(message, false, time);
	}

	public static void scheduleClientMessageToSend(Component message, boolean log) {
		scheduleClientMessageToSend(message, log, 0);
	}

	public static void scheduleClientMessageToSend(Component message, boolean log, long time) {
		scheduledClientMessages.add(new ScheduledClientMessage(message, log, time));
	}

	private static void handleScheduledClientMessages() {
		if (scheduledClientMessages.isEmpty() || CLIENT.player == null)
			return;
		for (ScheduledClientMessage scheduledClientMessage : scheduledClientMessages) {
			if (scheduledClientMessage.time() > Util.getMillis())
				continue;
			sendClientMessage(scheduledClientMessage.message(), scheduledClientMessage.log());
			scheduledClientMessages.remove(scheduledClientMessage);
		}
	}

	private record ScheduledClientMessage(Component message, boolean log, long time) {

	}

	public static boolean checkIfRegexIsValid(String regex, String... requiredCaptureGroups) {
		try {
			Pattern pattern = Pattern.compile(regex);
			for (String captureGroup : requiredCaptureGroups) {
				if (!regex.contains(captureGroup.startsWith("?<") ? captureGroup : "?<" + captureGroup + ">"))
					return false;
			}
		} catch (IllegalArgumentException exception) {
			return false;
		}
		return true;
	}
}