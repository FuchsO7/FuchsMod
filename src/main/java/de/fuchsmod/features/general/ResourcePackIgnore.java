package de.fuchsmod.features.general;

import de.fuchsmod.FuchsMod;
import de.fuchsmod.config.FuchsModConfig;
import de.fuchsmod.events.ClientPacketEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.util.Util;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;

import static de.fuchsmod.FuchsMod.LOGGER;
import static de.fuchsmod.FuchsMod.CONFIG;

public class ResourcePackIgnore {
    private static UUID packID;
    private static URI url;
    private static final Queue<ScheduledPacket> packetsToSend = new ArrayDeque<>();
    private static Connection connection;

    public static void init() {
        ClientPacketEvents.ON_RESOURCE_PACK_PUSH_PACKET.register(packet -> {
            packID = packet.id();
            url = URI.create(packet.url());
        });
        ClientPacketEvents.ON_NEW_CONNECTION.register(newConnection -> {
            connection = newConnection;
        });
        ClientTickEvents.END_CLIENT_TICK.register(_ -> {
            if (packetsToSend.isEmpty())
                return;
            ScheduledPacket scheduledPacket = packetsToSend.peek();
            if (scheduledPacket.time() < Util.getMillis())
                connection.send(packetsToSend.poll().packet());
        });
        LOGGER.debug("Initialized Server Resource Pack Ignore!");
    }

    public record ScheduledPacket (long time, Packet<?> packet) {
    }

    public static void imitateResourcePackDownload() {
        schedulePackets();
        sendResourcePackLink();
    }

    public static void sendResourcePackLink() {
        if (CONFIG.sendServerResourcePackDownloadLink)
            FuchsMod.scheduleClientMessageToSend(Component.empty()
                    .append(Component.translatable("fuchsmod.features.resource_pack_ignore.pack_url", url))
                    .withStyle(Style.EMPTY.withClickEvent(new ClickEvent.OpenUrl(url))),
                    true);
    }

    private static void schedulePackets() {
        if (CONFIG.serverResourcePackIgnoreMethod == FuchsModConfig.ServerResourcePackIgnoreMethods.Silent)
            return;
        long time = Util.getMillis();
        if (CONFIG.serverResourcePackIgnoreMethod == FuchsModConfig.ServerResourcePackIgnoreMethods.Decline) {
            packetsToSend.offer(new ScheduledPacket(time, new ServerboundResourcePackPacket(packID, ServerboundResourcePackPacket.Action.DECLINED)));
        } else {
            packetsToSend.offer(new ScheduledPacket(time, new ServerboundResourcePackPacket(packID, ServerboundResourcePackPacket.Action.ACCEPTED)));
            packetsToSend.offer(new ScheduledPacket(time + CONFIG.serverResourcePackIgnoreTimeMillis / 2, new ServerboundResourcePackPacket(packID, ServerboundResourcePackPacket.Action.DOWNLOADED)));
            packetsToSend.offer(new ScheduledPacket(time + CONFIG.serverResourcePackIgnoreTimeMillis, new ServerboundResourcePackPacket(packID, ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED)));
        }
        LOGGER.debug("Scheduled Serverbound Packets for Pack Download Imitation");
    }
}
