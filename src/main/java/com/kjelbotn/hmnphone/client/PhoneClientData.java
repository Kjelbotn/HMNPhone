package com.kjelbotn.hmnphone.client;

import java.util.ArrayList;
import java.util.List;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Latest server snapshot rendered by phone apps. */
public final class PhoneClientData {
    private static String number = "Henter…";
    private static int unread;
    private static int missed;
    private static List<String> contacts = List.of();
    private static List<Contact> contactEntries = List.of();
    private static List<String> messages = List.of();
    private static List<Message> messageEntries = List.of();
    private static List<String> calls = List.of();
    private static boolean loaded;

    private PhoneClientData() {}

    public static void accept(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            number = root.get("number").getAsString();
            unread = root.get("unread").getAsInt();
            missed = root.get("missed").getAsInt();
            contactEntries = readContacts(root.getAsJsonArray("contacts"));
            contacts = contactEntries.stream().map(item -> item.name() + "  ·  " + item.number()).toList();
            messageEntries = readMessages(root.getAsJsonArray("messages"));
            messages = messageEntries.stream().map(item -> (item.incoming() ? "Fra " : "Til ") + item.name() + ": " + item.body()).toList();
            calls = read(root.getAsJsonArray("calls"), item ->
                    item.get("direction").getAsString() + " · " + item.get("name").getAsString()
                            + " · " + item.get("status").getAsString());
            loaded = true;
        } catch (RuntimeException exception) {
            loaded = false;
        }
    }

    private static List<Contact> readContacts(JsonArray array) {\n        List<Contact> result = new ArrayList<>();\n        if (array != null) for (var value : array) {\n            JsonObject item = value.getAsJsonObject();\n            result.add(new Contact(item.get("name").getAsString(), item.get("number").getAsString()));\n        }\n        return List.copyOf(result);\n    }\n\n    private static List<Message> readMessages(JsonArray array) {\n        List<Message> result = new ArrayList<>();\n        if (array != null) for (var value : array) {\n            JsonObject item = value.getAsJsonObject();\n            result.add(new Message(item.get("name").getAsString(), item.get("number").getAsString(),\n                    item.get("body").getAsString(), item.get("incoming").getAsBoolean(),\n                    item.get("read").getAsBoolean(), item.get("timestamp").getAsLong()));\n        }\n        return List.copyOf(result);\n    }\n\n    private static List<String> read(JsonArray array, java.util.function.Function<JsonObject, String> mapper) {
        List<String> result = new ArrayList<>();
        if (array != null) for (var value : array) result.add(mapper.apply(value.getAsJsonObject()));
        return List.copyOf(result);
    }

    public static String number() { return number; }
    public static int unread() { return unread; }
    public static int missed() { return missed; }
    public static List<String> contacts() { return contacts; }\n    public static List<Contact> contactEntries() { return contactEntries; }\n    public static List<String> messages() { return messages; }\n    public static List<Message> messageEntries() { return messageEntries; }
    public static List<String> calls() { return calls; }
    public static boolean loaded() { return loaded; }\n\n    public record Contact(String name, String number) {}\n    public record Message(String name, String number, String body, boolean incoming, boolean read, long timestamp) {}\n}
