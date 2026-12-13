package com.kjelbotn.hmnphone.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * World-persistent, server-authoritative phone data.
 *
 * All player numbers, contacts, messages and call records live in the
 * Overworld SavedData file, so they survive restarts and dimension changes.
 */
public final class PhoneServerData extends SavedData {
    private static final String FILE_ID = "hmnphone_data";
    private static final int MAX_HISTORY = 2000;
    private static final SavedData.Factory<PhoneServerData> FACTORY =
            new SavedData.Factory<>(PhoneServerData::new, PhoneServerData::load);

    private final Map<UUID, PlayerPhone> players = new HashMap<>();
    private final Map<UUID, Set<UUID>> contacts = new HashMap<>();
    private final List<Message> messages = new ArrayList<>();
    private final List<CallRecord> calls = new ArrayList<>();
    private final Map<UUID, String> phoneNames = new HashMap<>();
    private final Map<UUID, List<String>> numberChoices = new HashMap<>();
    private final Set<UUID> setupComplete = new HashSet<>();
    private final Map<UUID, Map<String, SocialCredential>> socialAccounts = new HashMap<>();

    public static PhoneServerData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE_ID);
    }

    public PlayerPhone getOrCreatePlayer(UUID playerId, String playerName) {
        PlayerPhone existing = players.get(playerId);
        if (existing != null) {
            if (!setupComplete.contains(playerId) && !hasValidPrefix(existing.number().digits())) {
                String digits;
                do {
                    digits = generatePhoneDigits();
                } while (findByDigits(digits) != null);
                existing = new PlayerPhone(playerId, existing.name(), new PhoneNumber(digits));
                players.put(playerId, existing);
                setDirty();
            }
            if (!existing.name().equals(playerName)) {
                players.put(playerId, new PlayerPhone(playerId, playerName, existing.number()));
                setDirty();
            }
            return players.get(playerId);
        }

        String digits;
        do {
            digits = generatePhoneDigits();
        } while (findByDigits(digits) != null);

        PlayerPhone created = new PlayerPhone(playerId, playerName, new PhoneNumber(digits));
        players.put(playerId, created);
        contacts.putIfAbsent(playerId, new HashSet<>());
        setDirty();
        return created;
    }


    private static String generatePhoneDigits() {
        java.util.concurrent.ThreadLocalRandom random = java.util.concurrent.ThreadLocalRandom.current();
        int firstDigit = random.nextBoolean() ? 4 : 9;
        int suffix = random.nextInt(10_000_000);
        return firstDigit + String.format("%07d", suffix);
    }

    private static boolean hasValidPrefix(String digits) {
        return digits != null && digits.matches("[49]\\d{7}");
    }

    public boolean isSetupComplete(UUID player) { return setupComplete.contains(player); }

    public String phoneName(UUID player) {
        return phoneNames.getOrDefault(player, players.containsKey(player) ? players.get(player).name() : "Ukjent");
    }

    public List<String> getNumberChoices(UUID player) {
        List<String> existing = numberChoices.get(player);
        if (existing != null && existing.size() == 5 && existing.stream().allMatch(PhoneServerData::hasValidPrefix)) return List.copyOf(existing);
        Set<String> used = new HashSet<>();
        players.values().forEach(account -> used.add(account.number().digits()));
        List<String> choices = new ArrayList<>();
        while (choices.size() < 5) {
            String digits = String.format("%08d", java.util.concurrent.ThreadLocalRandom.current()
                    .nextInt(10_000_000, 100_000_000));
            if (!used.contains(digits) && !choices.contains(digits)) choices.add(digits);
        }
        numberChoices.put(player, choices);
        setDirty();
        return List.copyOf(choices);
    }

    public boolean completeSetup(UUID player, String displayName, String number) {
        PlayerPhone account = players.get(player);
        if (account == null || setupComplete.contains(player) || displayName == null
                || displayName.isBlank() || displayName.length() > 24) return false;
        List<String> choices = getNumberChoices(player);
        if (!choices.contains(number) || !hasValidPrefix(number)) return false;
        PlayerPhone owner = findByDigits(number);
        if (owner != null && !owner.id().equals(player)) return false;
        players.put(player, new PlayerPhone(player, account.name(), new PhoneNumber(number)));
        phoneNames.put(player, displayName.strip());
        setupComplete.add(player);
        numberChoices.remove(player);
        setDirty();
        return true;
    }

    public boolean registerSocial(UUID player, String platform, String username, String password) {
        if (!setupComplete.contains(player) || !Set.of("minegram", "snapcraft").contains(platform)
                || username == null || !username.matches("[A-Za-z0-9_]{3,20}")
                || password == null || password.length() < 4 || password.length() > 64) return false;
        Map<String, SocialCredential> accounts = socialAccounts.computeIfAbsent(player, ignored -> new HashMap<>());
        if (accounts.containsKey(platform)) return false;
        try {
            byte[] salt = new byte[16];
            new java.security.SecureRandom().nextBytes(salt);
            String hash = PhoneSecurity.hashPassword(password, salt);
            accounts.put(platform, new SocialCredential(username, java.util.Base64.getEncoder().encodeToString(salt), hash));
            setDirty();
            return true;
        } catch (java.security.GeneralSecurityException exception) {
            return false;
        }
    }

    public boolean hasSocialAccount(UUID player, String platform) {
        return socialAccounts.getOrDefault(player, Map.of()).containsKey(platform);
    }

    public String socialUsername(UUID player, String platform) {
        SocialCredential credential = socialAccounts.getOrDefault(player, Map.of()).get(platform);
        return credential == null ? "" : credential.username();
    }

    public PlayerPhone findByNumber(String input) {
        final String digits;
        try {
            digits = PhoneNumber.parse(input).digits();
        } catch (RuntimeException exception) {
            return null;
        }
        return findByDigits(digits);
    }

    private PlayerPhone findByDigits(String digits) {
        return players.values().stream()
                .filter(player -> player.number().digits().equals(digits))
                .findFirst().orElse(null);
    }

    public boolean addContact(UUID owner, UUID contact) {
        if (owner.equals(contact) || !players.containsKey(owner) || !players.containsKey(contact)) return false;
        boolean changed = contacts.computeIfAbsent(owner, ignored -> new HashSet<>()).add(contact);
        if (changed) setDirty();
        return changed;
    }

    public boolean removeContact(UUID owner, UUID contact) {
        Set<UUID> list = contacts.get(owner);
        boolean changed = list != null && list.remove(contact);
        if (changed) setDirty();
        return changed;
    }

    public Set<UUID> getContacts(UUID owner) {
        return Set.copyOf(contacts.getOrDefault(owner, Set.of()));
    }

    public Message sendMessage(UUID sender, String recipientNumber, String body) {
        PlayerPhone recipient = findByNumber(recipientNumber);
        if (recipient == null || body == null || body.isBlank()) return null;
        String cleanBody = body.strip();
        if (cleanBody.length() > 500) cleanBody = cleanBody.substring(0, 500);
        Message message = new Message(UUID.randomUUID(), sender, recipient.id(), cleanBody, System.currentTimeMillis(), false);
        messages.add(message);
        trim(messages);
        setDirty();
        return message;
    }

    public List<Message> getMessages(UUID player) {
        return messages.stream()
                .filter(message -> message.sender().equals(player) || message.recipient().equals(player))
                .toList();
    }

    public long getUnreadMessageCount(UUID player) {
        return messages.stream().filter(message -> message.recipient().equals(player) && !message.read()).count();
    }

    public long getMissedCallCount(UUID player) {
        return calls.stream().filter(call -> call.recipient().equals(player)
                && (call.status().equals("MISSED_OFFLINE") || call.status().equals("RINGING"))).count();
    }

    public void markMessagesRead(UUID player) {
        boolean changed = false;
        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);
            if (message.recipient().equals(player) && !message.read()) {
                messages.set(i, new Message(message.id(), message.sender(), message.recipient(),
                        message.body(), message.timestamp(), true));
                changed = true;
            }
        }
        if (changed) setDirty();
    }

    public CallRecord addCall(UUID caller, UUID recipient, String status) {
        CallRecord call = new CallRecord(UUID.randomUUID(), caller, recipient, System.currentTimeMillis(), status);
        calls.add(call);
        trim(calls);
        setDirty();
        return call;
    }

    public CallRecord getIncomingRingingCall(UUID player) {
        for (int i = calls.size() - 1; i >= 0; i--) {
            CallRecord call = calls.get(i);
            if (call.recipient().equals(player) && call.status().equals("RINGING")) return call;
        }
        return null;
    }

    public CallRecord getOutgoingRingingCall(UUID player) {
        for (int i = calls.size() - 1; i >= 0; i--) {
            CallRecord call = calls.get(i);
            if (call.caller().equals(player) && call.status().equals("RINGING")) return call;
        }
        return null;
    }

    public CallRecord getActiveCall(UUID player) {
        for (int i = calls.size() - 1; i >= 0; i--) {
            CallRecord call = calls.get(i);
            if ((call.caller().equals(player) || call.recipient().equals(player))
                    && call.status().equals("ANSWERED")) return call;
        }
        return null;
    }

    public void updateCallStatus(UUID callId, String status) {
        for (int i = 0; i < calls.size(); i++) {
            CallRecord call = calls.get(i);
            if (call.id().equals(callId)) {
                calls.set(i, new CallRecord(call.id(), call.caller(), call.recipient(), call.timestamp(), status));
                setDirty();
                return;
            }
        }
    }

    public List<CallRecord> getCalls(UUID player) {
        return calls.stream()
                .filter(call -> call.caller().equals(player) || call.recipient().equals(player))
                .toList();
    }

    public PlayerPhone getPlayer(UUID id) {
        return players.get(id);
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        ListTag playerList = new ListTag();
        players.values().forEach(player -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", player.id());
            entry.putString("name", player.name());
            entry.putString("number", player.number().digits());
            playerList.add(entry);
        });
        tag.put("players", playerList);

        ListTag contactList = new ListTag();
        contacts.forEach((owner, ids) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("owner", owner);
            ListTag idsTag = new ListTag();
            ids.forEach(id -> {
                CompoundTag contact = new CompoundTag();
                contact.putUUID("id", id);
                idsTag.add(contact);
            });
            entry.put("ids", idsTag);
            contactList.add(entry);
        });
        tag.put("contacts", contactList);

        ListTag messageList = new ListTag();
        messages.forEach(message -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", message.id());
            entry.putUUID("sender", message.sender());
            entry.putUUID("recipient", message.recipient());
            entry.putString("body", message.body());
            entry.putLong("timestamp", message.timestamp());
            entry.putBoolean("read", message.read());
            messageList.add(entry);
        });
        tag.put("messages", messageList);

        ListTag callList = new ListTag();
        calls.forEach(call -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", call.id());
            entry.putUUID("caller", call.caller());
            entry.putUUID("recipient", call.recipient());
            entry.putLong("timestamp", call.timestamp());
            entry.putString("status", call.status());
            callList.add(entry);
        });
        tag.put("calls", callList);

        ListTag profileList = new ListTag();
        phoneNames.forEach((id, name) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            entry.putString("name", name);
            entry.putBoolean("setup", setupComplete.contains(id));
            profileList.add(entry);
        });
        tag.put("phoneProfiles", profileList);

        ListTag choicesList = new ListTag();
        numberChoices.forEach((id, choices) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            ListTag numbers = new ListTag();
            choices.forEach(number -> numbers.add(net.minecraft.nbt.StringTag.valueOf(number)));
            entry.put("numbers", numbers);
            choicesList.add(entry);
        });
        tag.put("numberChoices", choicesList);

        ListTag socialList = new ListTag();
        socialAccounts.forEach((id, accounts) -> accounts.forEach((platform, credential) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            entry.putString("platform", platform);
            entry.putString("username", credential.username());
            entry.putString("salt", credential.salt());
            entry.putString("hash", credential.hash());
            socialList.add(entry);
        }));
        tag.put("socialAccounts", socialList);
        return tag;
    }

    public static PhoneServerData load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        PhoneServerData data = new PhoneServerData();
        ListTag playerList = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < playerList.size(); i++) {
            CompoundTag entry = playerList.getCompound(i);
            try {
                UUID id = entry.getUUID("id");
                data.players.put(id, new PlayerPhone(id, entry.getString("name"),
                        new PhoneNumber(entry.getString("number"))));
            } catch (RuntimeException ignored) {
                // Ignore malformed entries rather than preventing the world from loading.
            }
        }

        ListTag contactList = tag.getList("contacts", Tag.TAG_COMPOUND);
        for (int i = 0; i < contactList.size(); i++) {
            CompoundTag entry = contactList.getCompound(i);
            try {
                UUID owner = entry.getUUID("owner");
                Set<UUID> ids = new HashSet<>();
                ListTag idsTag = entry.getList("ids", Tag.TAG_COMPOUND);
                for (int j = 0; j < idsTag.size(); j++) ids.add(idsTag.getCompound(j).getUUID("id"));
                data.contacts.put(owner, ids);
            } catch (RuntimeException ignored) {
                // Skip invalid contact records.
            }
        }

        ListTag messageList = tag.getList("messages", Tag.TAG_COMPOUND);
        for (int i = 0; i < messageList.size(); i++) {
            CompoundTag entry = messageList.getCompound(i);
            try {
                data.messages.add(new Message(entry.getUUID("id"), entry.getUUID("sender"),
                        entry.getUUID("recipient"), entry.getString("body"),
                        entry.getLong("timestamp"), entry.getBoolean("read")));
            } catch (RuntimeException ignored) {
                // Skip invalid messages.
            }
        }

        ListTag callList = tag.getList("calls", Tag.TAG_COMPOUND);
        for (int i = 0; i < callList.size(); i++) {
            CompoundTag entry = callList.getCompound(i);
            try {
                data.calls.add(new CallRecord(entry.getUUID("id"), entry.getUUID("caller"),
                        entry.getUUID("recipient"), entry.getLong("timestamp"), entry.getString("status")));
            } catch (RuntimeException ignored) {
                // Skip invalid call records.
            }
        }
        ListTag profileList = tag.getList("phoneProfiles", Tag.TAG_COMPOUND);
        for (int i = 0; i < profileList.size(); i++) {
            CompoundTag entry = profileList.getCompound(i);
            try {
                UUID id = entry.getUUID("id");
                data.phoneNames.put(id, entry.getString("name"));
                if (entry.getBoolean("setup")) data.setupComplete.add(id);
            } catch (RuntimeException ignored) {}
        }

        ListTag choicesList = tag.getList("numberChoices", Tag.TAG_COMPOUND);
        for (int i = 0; i < choicesList.size(); i++) {
            CompoundTag entry = choicesList.getCompound(i);
            try {
                UUID id = entry.getUUID("id");
                List<String> choices = new ArrayList<>();
                ListTag numbers = entry.getList("numbers", Tag.TAG_STRING);
                for (int j = 0; j < numbers.size(); j++) choices.add(numbers.getString(j));
                if (choices.size() == 5) data.numberChoices.put(id, choices);
            } catch (RuntimeException ignored) {}
        }

        ListTag socialList = tag.getList("socialAccounts", Tag.TAG_COMPOUND);
        for (int i = 0; i < socialList.size(); i++) {
            CompoundTag entry = socialList.getCompound(i);
            try {
                UUID id = entry.getUUID("id");
                data.socialAccounts.computeIfAbsent(id, ignored -> new HashMap<>()).put(
                        entry.getString("platform"), new SocialCredential(entry.getString("username"),
                                entry.getString("salt"), entry.getString("hash")));
            } catch (RuntimeException ignored) {}
        }
        return data;
    }

    private static <T> void trim(List<T> list) {
        while (list.size() > MAX_HISTORY) list.remove(0);
    }

    public record PlayerPhone(UUID id, String name, PhoneNumber number) {}
    public record SocialCredential(String username, String salt, String hash) {}
    public record Message(UUID id, UUID sender, UUID recipient, String body, long timestamp, boolean read) {}
    public record CallRecord(UUID id, UUID caller, UUID recipient, long timestamp, String status) {}
}
