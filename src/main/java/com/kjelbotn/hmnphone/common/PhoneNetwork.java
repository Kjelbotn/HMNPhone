package com.kjelbotn.hmnphone.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.Gson;
import com.kjelbotn.hmnphone.HMNPhone;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server-authoritative data snapshots for the HMN Phone interface. */
public final class PhoneNetwork {
    private static final Gson GSON = new Gson();

    private PhoneNetwork() {}

    public record RequestSnapshot(int appId) implements CustomPacketPayload {
        public static final Type<RequestSnapshot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(HMNPhone.MOD_ID, "request_snapshot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestSnapshot> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, RequestSnapshot::appId, RequestSnapshot::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record PhoneAction(String action, String number, String text) implements CustomPacketPayload {
        public static final Type<PhoneAction> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(HMNPhone.MOD_ID, "phone_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PhoneAction> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PhoneAction::action,
                        ByteBufCodecs.STRING_UTF8, PhoneAction::number,
                        ByteBufCodecs.STRING_UTF8, PhoneAction::text, PhoneAction::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record PhoneSnapshot(String json) implements CustomPacketPayload {
        public static final Type<PhoneSnapshot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(HMNPhone.MOD_ID, "phone_snapshot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PhoneSnapshot> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PhoneSnapshot::json, PhoneSnapshot::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(RequestSnapshot.TYPE, RequestSnapshot.STREAM_CODEC, PhoneNetwork::handleRequest);
        registrar.playToServer(PhoneAction.TYPE, PhoneAction.STREAM_CODEC, PhoneNetwork::handleAction);
        registrar.playToClient(PhoneSnapshot.TYPE, PhoneSnapshot.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> com.kjelbotn.hmnphone.client.PhoneClientData.accept(payload.json())));
    }

    public static void requestSnapshot(int appId) {
        PacketDistributor.sendToServer(new RequestSnapshot(appId));
    }

    public static void sendAction(String action, String number, String text) {
        PacketDistributor.sendToServer(new PhoneAction(action, number == null ? "" : number, text == null ? "" : text));
    }

    private static void handleAction(PhoneAction action, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        context.enqueueWork(() -> {
            PhoneServerData data = PhoneServerData.get(player.server);
            data.getOrCreatePlayer(player.getUUID(), player.getGameProfile().getName());
            ServerPlayer other = null;
            switch (action.action()) {
                case "setup" -> {
                    data.completeSetup(player.getUUID(), action.text(), action.number());
                }
                case "social_register_minegram", "social_register_snapcraft" -> {
                    String platform = action.action().substring("social_register_".length());
                    data.registerSocial(player.getUUID(), platform, action.number(), action.text());
                }
                case "message" -> {
                    if (action.text().isBlank() || action.text().length() > 500) return;
                    var sent = data.sendMessage(player.getUUID(), action.number(), action.text());
                    if (sent == null) return;
                    var recipient = data.findByNumber(action.number());
                    if (recipient != null) other = player.server.getPlayerList().getPlayer(recipient.id());
                }
                case "contact_add", "contact_remove", "call" -> {
                    var target = data.findByNumber(action.number());
                    if (target == null || target.id().equals(player.getUUID())) return;
                    if (action.action().equals("contact_add")) data.addContact(player.getUUID(), target.id());
                    else if (action.action().equals("contact_remove")) data.removeContact(player.getUUID(), target.id());
                    else {
                        ServerPlayer online = player.server.getPlayerList().getPlayer(target.id());
                        data.addCall(player.getUUID(), target.id(), online == null ? "MISSED_OFFLINE" : "RINGING");
                        other = online;
                    }
                }
                case "answer", "decline", "end", "cancel" -> {
                    PhoneServerData.CallRecord call = switch (action.action()) {
                        case "end" -> data.getActiveCall(player.getUUID());
                        case "cancel" -> data.getOutgoingRingingCall(player.getUUID());
                        default -> data.getIncomingRingingCall(player.getUUID());
                    };
                    if (call == null) return;
                    if (action.action().equals("answer")) data.updateCallStatus(call.id(), "ANSWERED");
                    else data.updateCallStatus(call.id(), action.action().equals("decline") ? "DECLINED"
                            : action.action().equals("cancel") ? "CANCELLED" : "ENDED");
                    java.util.UUID otherId = call.caller().equals(player.getUUID()) ? call.recipient() : call.caller();
                    other = player.server.getPlayerList().getPlayer(otherId);
                }
                default -> { return; }
            }
            sendSnapshot(player, data);
            if (other != null) sendSnapshot(other, data);
        });
    }

    private static void handleRequest(RequestSnapshot request, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        context.enqueueWork(() -> {
            PhoneServerData data = PhoneServerData.get(player.server);
            data.getOrCreatePlayer(player.getUUID(), player.getGameProfile().getName());
            if (request.appId() == 1) data.markMessagesRead(player.getUUID());
            sendSnapshot(player, data);
        });
    }

    private static void sendSnapshot(ServerPlayer player, PhoneServerData data) {
        PhoneServerData.PlayerPhone account = data.getOrCreatePlayer(player.getUUID(), player.getGameProfile().getName());
        JsonObject root = new JsonObject();
        root.addProperty("number", account.number().formatted());
        root.addProperty("unread", data.getUnreadMessageCount(player.getUUID()));
        root.addProperty("missed", data.getMissedCallCount(player.getUUID()));
        root.addProperty("setupComplete", data.isSetupComplete(player.getUUID()));
        root.addProperty("phoneName", data.phoneName(player.getUUID()));
        root.addProperty("minegramRegistered", data.hasSocialAccount(player.getUUID(), "minegram"));
        root.addProperty("snapcraftRegistered", data.hasSocialAccount(player.getUUID(), "snapcraft"));
        root.addProperty("minegramUsername", data.socialUsername(player.getUUID(), "minegram"));
        root.addProperty("snapcraftUsername", data.socialUsername(player.getUUID(), "snapcraft"));
        JsonArray choices = new JsonArray();
        if (!data.isSetupComplete(player.getUUID())) data.getNumberChoices(player.getUUID()).forEach(choices::add);
        root.add("numberChoices", choices);

        JsonArray contacts = new JsonArray();
        int contactCount = 0;
        for (var id : data.getContacts(player.getUUID())) {
            if (contactCount++ >= 100) break;
            var contact = data.getPlayer(id);
            if (contact == null) continue;
            JsonObject item = new JsonObject();
            item.addProperty("name", contact.name());
            item.addProperty("number", contact.number().formatted());
            contacts.add(item);
        }
        root.add("contacts", contacts);

        JsonArray messages = new JsonArray();
        var allMessages = data.getMessages(player.getUUID());
        for (int i = Math.max(0, allMessages.size() - 40); i < allMessages.size(); i++) {
            var message = allMessages.get(i);
            boolean incoming = message.recipient().equals(player.getUUID());
            var other = data.getPlayer(incoming ? message.sender() : message.recipient());
            JsonObject item = new JsonObject();
            item.addProperty("name", other == null ? "Ukjent" : data.phoneName(other.id()));
            item.addProperty("number", other == null ? "" : other.number().formatted());
            item.addProperty("body", message.body());
            item.addProperty("incoming", incoming);
            item.addProperty("read", message.read());
            item.addProperty("timestamp", message.timestamp());
            messages.add(item);
        }
        root.add("messages", messages);

        JsonArray calls = new JsonArray();
        var allCalls = data.getCalls(player.getUUID());
        for (int i = Math.max(0, allCalls.size() - 40); i < allCalls.size(); i++) {
            var call = allCalls.get(i);
            boolean outgoing = call.caller().equals(player.getUUID());
            var other = data.getPlayer(outgoing ? call.recipient() : call.caller());
            JsonObject item = new JsonObject();
            item.addProperty("name", other == null ? "Ukjent" : data.phoneName(other.id()));
            item.addProperty("direction", outgoing ? "Utgående" : "Innkommende");
            item.addProperty("status", call.status());
            item.addProperty("timestamp", call.timestamp());
            calls.add(item);
        }
        root.add("calls", calls);

        PhoneServerData.CallRecord currentCall = data.getIncomingRingingCall(player.getUUID());
        boolean incomingCall = currentCall != null;
        if (currentCall == null) currentCall = data.getOutgoingRingingCall(player.getUUID());
        if (currentCall == null) currentCall = data.getActiveCall(player.getUUID());
        if (currentCall != null) {
            java.util.UUID otherId = currentCall.caller().equals(player.getUUID())
                    ? currentCall.recipient() : currentCall.caller();
            var other = data.getPlayer(otherId);
            JsonObject call = new JsonObject();
            call.addProperty("name", other == null ? "Ukjent" : data.phoneName(other.id()));
            call.addProperty("number", other == null ? "" : other.number().formatted());
            call.addProperty("status", currentCall.status());
            call.addProperty("incoming", incomingCall);
            root.add("currentCall", call);
        } else {
            root.add("currentCall", com.google.gson.JsonNull.INSTANCE);
        }
        PacketDistributor.sendToPlayer(player, new PhoneSnapshot(GSON.toJson(root)));
    }
}
