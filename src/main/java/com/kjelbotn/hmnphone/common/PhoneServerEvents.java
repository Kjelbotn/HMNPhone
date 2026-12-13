package com.kjelbotn.hmnphone.common;

import java.util.UUID;

import com.kjelbotn.hmnphone.HMNPhone;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Server-side account provisioning and first playable command interface. */
@EventBusSubscriber(modid = HMNPhone.MOD_ID)
public final class PhoneServerEvents {
    private PhoneServerEvents() {}

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PhoneServerData.PlayerPhone account = PhoneServerData.get(player.server)
                .getOrCreatePlayer(player.getUUID(), player.getGameProfile().getName());
        player.sendSystemMessage(Component.literal("§aHMN Phone §8» §7Ditt nummer er §f" + account.number().formatted()));
        PhoneServerData data = PhoneServerData.get(player.server);
        long unread = data.getUnreadMessageCount(player.getUUID());
        long missed = data.getMissedCallCount(player.getUUID());
        if (unread > 0) player.sendSystemMessage(Component.literal("§bHMN Phone §8» §fDu har " + unread + " uleste melding(er). Bruk §e/phone inbox§f."));
        if (missed > 0) player.sendSystemMessage(Component.literal("§eHMN Phone §8» §fDu har " + missed + " ubesvarte anrop. Bruk §e/phone history§f."));
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("phone")
                .then(Commands.literal("number").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    var account = account(player);
                    context.getSource().sendSuccess(() -> Component.literal("Ditt HMN Phone-nummer: §a" + account.number().formatted()), false);
                    return 1;
                }))
                .then(Commands.literal("contact")
                        .then(Commands.literal("add").then(Commands.argument("number", StringArgumentType.word())
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    PhoneServerData data = PhoneServerData.get(player.server);
                                    var target = data.findByNumber(StringArgumentType.getString(context, "number"));
                                    if (target == null) {
                                        context.getSource().sendFailure(Component.literal("Fant ikke dette telefonnummeret."));
                                        return 0;
                                    }
                                    boolean added = data.addContact(player.getUUID(), target.id());
                                    context.getSource().sendSuccess(() -> Component.literal(added
                                            ? "§a" + target.name() + " ble lagt til i kontaktene dine."
                                            : "§eDette er allerede en kontakt (eller ditt eget nummer)."), false);
                                    return added ? 1 : 0;
                                })))
                        .then(Commands.literal("remove").then(Commands.argument("number", StringArgumentType.word())
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    PhoneServerData data = PhoneServerData.get(player.server);
                                    var target = data.findByNumber(StringArgumentType.getString(context, "number"));
                                    boolean removed = target != null && data.removeContact(player.getUUID(), target.id());
                                    context.getSource().sendSuccess(() -> Component.literal(removed
                                            ? "§aKontakt fjernet." : "§eFant ingen kontakt med det nummeret."), false);
                                    return removed ? 1 : 0;
                                })))
                        .then(Commands.literal("list").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            PhoneServerData data = PhoneServerData.get(player.server);
                            var ids = data.getContacts(player.getUUID());
                            context.getSource().sendSuccess(() -> Component.literal("§6Kontakter (" + ids.size() + "):"), false);
                            for (UUID id : ids) {
                                var contact = data.getPlayer(id);
                                if (contact != null) context.getSource().sendSuccess(() ->
                                        Component.literal("§f" + contact.name() + " §8— §a" + contact.number().formatted()), false);
                            }
                            return ids.size();
                        })))
                .then(Commands.literal("message")
                        .then(Commands.argument("number", StringArgumentType.word())
                                .then(Commands.argument("message", MessageArgument.message())
                                        .executes(context -> {
                                            ServerPlayer sender = context.getSource().getPlayerOrException();
                                            PhoneServerData data = PhoneServerData.get(sender.server);
                                            String body = MessageArgument.getMessage(context, "message").getString();
                                            var message = data.sendMessage(sender.getUUID(),
                                                    StringArgumentType.getString(context, "number"), body);
                                            if (message == null) {
                                                context.getSource().sendFailure(Component.literal("Ugyldig nummer eller tom melding."));
                                                return 0;
                                            }
                                            var recipient = data.findByNumber(StringArgumentType.getString(context, "number"));
                                            ServerPlayer online = sender.server.getPlayerList().getPlayer(recipient.id());
                                            if (online != null) online.sendSystemMessage(Component.literal(
                                                    "§b[HMN SMS] §f" + sender.getGameProfile().getName() + "§7: " + body));
                                            context.getSource().sendSuccess(() -> Component.literal(
                                                    "§aMelding sendt til " + recipient.name() + " (" + recipient.number().formatted() + ")."), false);
                                            return 1;
                                        }))))
                .then(Commands.literal("call")
                        .then(Commands.literal("answer").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            PhoneServerData data = PhoneServerData.get(player.server);
                            var incoming = data.getIncomingRingingCall(player.getUUID());
                            if (incoming == null) {
                                context.getSource().sendFailure(Component.literal("Du har ingen innkommende anrop å svare på."));
                                return 0;
                            }
                            data.updateCallStatus(incoming.id(), "ANSWERED");
                            ServerPlayer caller = player.server.getPlayerList().getPlayer(incoming.caller());
                            if (caller != null) caller.sendSystemMessage(Component.literal(
                                    "§a[HMN Phone] §f" + player.getGameProfile().getName() + " svarte."));
                            context.getSource().sendSuccess(() -> Component.literal(
                                    "§aDu svarte på anropet. Samtalen er koblet opp."), false);
                            return 1;
                        }))
                        .then(Commands.literal("decline").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            PhoneServerData data = PhoneServerData.get(player.server);
                            var incoming = data.getIncomingRingingCall(player.getUUID());
                            if (incoming == null) {
                                context.getSource().sendFailure(Component.literal("Du har ingen innkommende anrop å avvise."));
                                return 0;
                            }
                            data.updateCallStatus(incoming.id(), "DECLINED");
                            ServerPlayer caller = player.server.getPlayerList().getPlayer(incoming.caller());
                            if (caller != null) caller.sendSystemMessage(Component.literal(
                                    "§e[HMN Phone] §f" + player.getGameProfile().getName() + " avviste anropet."));
                            context.getSource().sendSuccess(() -> Component.literal("§eDu avviste anropet."), false);
                            return 1;
                        }))
                        .then(Commands.literal("end").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            PhoneServerData data = PhoneServerData.get(player.server);
                            var active = data.getActiveCall(player.getUUID());
                            if (active == null) {
                                context.getSource().sendFailure(Component.literal("Du er ikke i en aktiv samtale."));
                                return 0;
                            }
                            data.updateCallStatus(active.id(), "ENDED");
                            UUID otherId = active.caller().equals(player.getUUID())
                                    ? active.recipient() : active.caller();
                            ServerPlayer other = player.server.getPlayerList().getPlayer(otherId);
                            if (other != null) other.sendSystemMessage(Component.literal(
                                    "§7[HMN Phone] §f" + player.getGameProfile().getName() + " avsluttet samtalen."));
                            context.getSource().sendSuccess(() -> Component.literal("§7Samtalen er avsluttet."), false);
                            return 1;
                        }))
                        .then(Commands.argument("number", StringArgumentType.word()).executes(context -> {
                            ServerPlayer caller = context.getSource().getPlayerOrException();
                            PhoneServerData data = PhoneServerData.get(caller.server);
                            var recipient = data.findByNumber(StringArgumentType.getString(context, "number"));
                            if (recipient == null || recipient.id().equals(caller.getUUID())) {
                                context.getSource().sendFailure(Component.literal("Fant ikke et gyldig telefonnummer."));
                                return 0;
                            }
                            ServerPlayer online = caller.server.getPlayerList().getPlayer(recipient.id());
                            String status = online == null ? "MISSED_OFFLINE" : "RINGING";
                            data.addCall(caller.getUUID(), recipient.id(), status);
                            if (online != null) online.sendSystemMessage(Component.literal(
                                    "§a[HMN Phone] §f" + caller.getGameProfile().getName() + "§7 ringer deg."));
                            context.getSource().sendSuccess(() -> Component.literal(online == null
                                    ? "§e" + recipient.name() + " er frakoblet. Anropet er loggført."
                                    : "§aRinger " + recipient.name() + "…"), false);
                            return 1;
                        })))
                .then(Commands.literal("inbox").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    PhoneServerData data = PhoneServerData.get(player.server);
                    var messages = data.getMessages(player.getUUID());
                    context.getSource().sendSuccess(() -> Component.literal("§6SMS-innboks (" + messages.size() + "):"), false);
                    for (var message : messages) {
                        boolean incoming = message.recipient().equals(player.getUUID());
                        UUID otherId = incoming ? message.sender() : message.recipient();
                        var other = data.getPlayer(otherId);
                        String name = other == null ? "Ukjent" : other.name();
                        String direction = incoming ? "§bFra " : "§7Til ";
                        String unreadMark = incoming && !message.read() ? " §e[ULest]" : "";
                        context.getSource().sendSuccess(() -> Component.literal(direction + name + unreadMark + "§8: §f" + message.body()), false);
                    }
                    data.markMessagesRead(player.getUUID());
                    return messages.size();
                }))
                .then(Commands.literal("history").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    PhoneServerData data = PhoneServerData.get(player.server);
                    var calls = data.getCalls(player.getUUID());
                    context.getSource().sendSuccess(() -> Component.literal("§6Samtalelogg (" + calls.size() + "):"), false);
                    for (var call : calls) {
                        UUID otherId = call.caller().equals(player.getUUID()) ? call.recipient() : call.caller();
                        var other = data.getPlayer(otherId);
                        String name = other == null ? "Ukjent" : other.name();
                        context.getSource().sendSuccess(() -> Component.literal("§f" + name + " §8— §7" + call.status()), false);
                    }
                    var messages = data.getMessages(player.getUUID());
                    long unread = messages.stream().filter(m -> m.recipient().equals(player.getUUID()) && !m.read()).count();
                    context.getSource().sendSuccess(() -> Component.literal("§6Meldinger: " + messages.size() + " totalt, " + unread + " uleste."), false);
                    return calls.size() + messages.size();
                })));
    }

    private static PhoneServerData.PlayerPhone account(ServerPlayer player) {
        return PhoneServerData.get(player.server).getOrCreatePlayer(player.getUUID(), player.getGameProfile().getName());
    }
}
