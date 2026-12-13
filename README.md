# HMN Phone

An iPhone-inspired smartphone system for Minecraft 1.21.1 (NeoForge).

## Vision

HMN Phone is a server-aware smartphone opened with a configurable hotkey (default: **M**). It is a fully virtual interface: no phone block or inventory item is required.

### Core requirements

- Modern iPhone-inspired interface with home screen, app navigation, notifications and settings.
- Unique, persistent eight-digit player phone numbers, displayed as `461 25 167`.
- Server-authoritative player identity, contacts, messages, calls, privacy and social data.
- Client-side presentation and media playback; server-side persistence and permission checks.
- Modular app API so additional apps can be added without changing the phone core.

### Planned apps

Phone, Messages, Map, YouTube, Twitch, App Store, Camera, Browser, Minegram, SnapCraft, Settings, Music, Marketplace and HMN Pay.

## Technical direction

- Minecraft 1.21.1
- NeoForge 21.1.x
- Java 21
- Gradle / ModDevGradle
- Mod ID: `hmnphone`
- Package: `com.kjelbotn.hmnphone`

## Development phases

1. **Foundation:** project setup, client hotkey, animated phone shell, app navigation, settings and persistent player phone numbers.
2. **Communication:** contacts, private messages, group chats, calls and notifications.
3. **Social:** camera/gallery, Minegram and SnapCraft.
4. **World services:** live map, location sharing and server marketplace.
5. **Media:** embedded video/audio playback, Twitch streams and music.
6. **App Store:** modular app registration, installation and updates.

## Phone number rules

- Exactly eight digits, stored as a string (never as an integer).
- Display format: three digits, two digits, three digits (for example `461 25 167`).
- Numbers are assigned server-side and remain bound to the player's UUID.
- Allocation must check uniqueness and be safe if multiple players join simultaneously.
- A player's number must survive restarts and world transfers.

## Media note

Video playback with sound is a first-class requirement. The media subsystem will be isolated behind a provider/player abstraction so codec, rendering, audio routing and platform limitations can be handled without coupling them to the phone UI. YouTube and Twitch integrations must respect each service's current playback and access rules.

## Build

Requires JDK 21 and Gradle. Run:

```bash
gradle build
```

The NeoForge MDK setup follows the official 1.21.1 ModDevGradle workflow.
