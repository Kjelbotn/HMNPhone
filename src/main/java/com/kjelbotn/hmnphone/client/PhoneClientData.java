package com.kjelbotn.hmnphone.client;

import java.util.ArrayList;
import java.util.List;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Latest server snapshot rendered by phone apps. */
public final class PhoneClientData {
    private static String number = "Henter…";
    private static String phoneName = "";
    private static List<String> numberChoices = List.of();
    private static boolean setupComplete;
    private static boolean minegramRegistered;
    private static boolean snapcraftRegistered;
    private static String minegramUsername = "";
    private static String snapcraftUsername = "";
    private static int unread;
    private static int missed;
    private static List<String> contacts = List.of();
    private static List<Contact> contactEntries = List.of();
    private static List<String> messages = List.of();
    private static List<Message> messageEntries = List.of();
    private static List<String> calls = List.of();
    private static CurrentCall currentCall;
    private static boolean loaded;

    private PhoneClientData() {}

    public static void accept(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            number = root.get("number").getAsString();
            phoneName = root.has("phoneName") ? root.get("phoneName").getAsString() : "";
            setupComplete = root.has("setupComplete") && root.get("setupComplete").getAsBoolean();
            minegramRegistered = root.has("minegramRegistered") && root.get("minegramRegistered").getAsBoolean();
            snapcraftRegistered = root.has("snapcraftRegistered") && root.get("snapcraftRegistered").getAsBoolean();
            minegramUsername = root.has("minegramUsername") ? root.get("minegramUsername").getAsString() : "";
            snapcraftUsername = root.has("snapcraftUsername") ? root.get("snapcraftUsername").getAsString() : "";
            numberChoices = new ArrayList<>();
            if (root.has("numberChoices") && root.getAsJsonArray("numberChoices") != null)
                for (var choice : root.getAsJsonArray("numberChoices")) numberChoices.add(choice.getAsString());
            unread = root.get("unread").getAsInt();
            missed = root.get("missed").getAsInt();
            contactEntries = readContacts(root.getAsJsonArray("contacts"));
            contacts = contactEntries.stream().map(item -> item.name() + "  ·  " + item.number()).toList();
            messageEntries = readMessages(root.getAsJsonArray("messages"));
            messages = messageEntries.stream().map(item -> (item.incoming() ? "Fra " : "Til ") + item.name() + ": " + item.body()).toList();
            calls = read(root.getAsJsonArray("calls"), item ->
                    item.get("direction").getAsString() + " · " + item.get("name").getAsString()
                            + " · " + item.get("status").getAsString());
            var callJson = root.get("currentCall");
            currentCall = callJson == null || callJson.isJsonNull() ? null : new CurrentCall(
                    callJson.getAsJsonObject().get("name").getAsString(),
                    callJson.getAsJsonObject().get("number").getAsString(),
                    callJson.getAsJsonObject().get("status").getAsString(),
                    callJson.getAsJsonObject().get("incoming").getAsBoolean());
            loaded = true;
        } catch (RuntimeException exception) {
            loaded = false;
        }
    }

    private static List<Contact> readContacts(JsonArray array) {
        List<Contact> result = new ArrayList<>();
        if (array != null) for (var value : array) {
            JsonObject item = value.getAsJsonObject();
            result.add(new Contact(item.get("name").getAsString(), item.get("number").getAsString()));
        }
        return List.copyOf(result);
    }

    private static List<Message> readMessages(JsonArray array) {
        List<Message> result = new ArrayList<>();
        if (array != null) for (var value : array) {
            JsonObject item = value.getAsJsonObject();
            result.add(new Message(item.get("name").getAsString(), item.get("number").getAsString(),
                    item.get("body").getAsString(), item.get("incoming").getAsBoolean(),
                    item.get("read").getAsBoolean(), item.get("timestamp").getAsLong()));
        }
        return List.copyOf(result);
    }

    private static List<String> read(JsonArray array, java.util.function.Function<JsonObject, String> mapper) {
        List<String> result = new ArrayList<>();
        if (array != null) for (var value : array) result.add(mapper.apply(value.getAsJsonObject()));
        return List.copyOf(result);
    }

    public static String number() { return number; }
    public static String phoneName() { return phoneName; }
    public static List<String> numberChoices() { return List.copyOf(numberChoices); }
    public static boolean setupComplete() { return setupComplete; }
    public static boolean minegramRegistered() { return minegramRegistered; }
    public static boolean snapcraftRegistered() { return snapcraftRegistered; }
    public static String minegramUsername() { return minegramUsername; }
    public static String snapcraftUsername() { return snapcraftUsername; }
    public static int unread() { return unread; }
    public static int missed() { return missed; }
    public static List<String> contacts() { return contacts; }
    public static List<Contact> contactEntries() { return contactEntries; }
    public static List<String> messages() { return messages; }
    public static List<Message> messageEntries() { return messageEntries; }
    public static List<String> calls() { return calls; }
    public static CurrentCall currentCall() { return currentCall; }
    public static boolean loaded() { return loaded; }

    public record CurrentCall(String name, String number, String status, boolean incoming) {}
    public record Contact(String name, String number) {}
    public record Message(String name, String number, String body, boolean incoming, boolean read, long timestamp) {}
}
