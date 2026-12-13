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

    public record PhoneSnapshot(String json) implements CustomPacketPayload {
        public static final Type<PhoneSnapshot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(HMNPhone.MOD_ID, "phone_snapshot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PhoneSnapshot> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PhoneSnapshot::json, PhoneSnapshot::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(RequestSnapshot.TYPE, RequestSnapshot.STREAM_CODEC, PhoneNetwork::handleRequest);
        registrar.playToClient(PhoneSnapshot.TYPE, PhoneSnapshot.STREAM_CODEC, (payload, context) ->
                context.enqueueWork(() -> com.kjelbotn.hmnphone.client.PhoneClientData.accept(payload.json())));
    }

    public static void requestSnapshot(int appId) {
        PacketDistributor.sendToServer(new RequestSnapshot(appId));
    }

    private static void handleRequest(RequestSnapshot request, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        PhoneServerData data = PhoneServerData.get(player.server);
        PhoneServerData.PlayerPhone account = data.getOrCreatePlayer(player.getUUID(), player.getGameProfile().getName());
        if (request.appId() == 1) data.markMessagesRead(player.getUUID());

        JsonObject root = new JsonObject();
        root.addProperty("number", account.number().formatted());
        root.addProperty("unread", data.getUnreadMessageCount(player.getUUID()));
        root.addProperty("missed", data.getMissedCallCount(player.getUUID()));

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
            item.addProperty("name", other == null ? "Ukjent" : other.name());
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
            item.addProperty("name", other == null ? "Ukjent" : other.name());
            item.addProperty("direction", outgoing ? "Utgående" : "Innkommende");
            item.addProperty("status", call.status());
            item.addProperty("timestamp", call.timestamp());
            calls.add(item);
        }
        root.add("calls", calls);
        PacketDistributor.sendToPlayer(player, new PhoneSnapshot(GSON.toJson(root)));
    }
}
