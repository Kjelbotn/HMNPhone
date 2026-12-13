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
    private static List<String> messages = List.of();
    private static List<String> calls = List.of();
    private static boolean loaded;

    private PhoneClientData() {}

    public static void accept(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            number = root.get("number").getAsString();
            unread = root.get("unread").getAsInt();
            missed = root.get("missed").getAsInt();
            contacts = read(root.getAsJsonArray("contacts"), item ->
                    item.get("name").getAsString() + "  ·  " + item.get("number").getAsString());
            messages = read(root.getAsJsonArray("messages"), item ->
                    (item.get("incoming").getAsBoolean() ? "Fra " : "Til ") + item.get("name").getAsString()
                            + ": " + item.get("body").getAsString());
            calls = read(root.getAsJsonArray("calls"), item ->
                    item.get("direction").getAsString() + " · " + item.get("name").getAsString()
                            + " · " + item.get("status").getAsString());
            loaded = true;
        } catch (RuntimeException exception) {
            loaded = false;
        }
    }

    private static List<String> read(JsonArray array, java.util.function.Function<JsonObject, String> mapper) {
        List<String> result = new ArrayList<>();
        if (array != null) for (var value : array) result.add(mapper.apply(value.getAsJsonObject()));
        return List.copyOf(result);
    }

    public static String number() { return number; }
    public static int unread() { return unread; }
    public static int missed() { return missed; }
    public static List<String> contacts() { return contacts; }
    public static List<String> messages() { return messages; }
    public static List<String> calls() { return calls; }
    public static boolean loaded() { return loaded; }
}
