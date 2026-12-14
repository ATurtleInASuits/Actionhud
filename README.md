# Auction HUD (Fabric, client-side)

A client-side auction overlay for Minecraft. Pick any item from the whole game, set price, time and a short text, press start,
and a panel appears at the top centre with: time left, item and worth, the top 3 bids and the next minimum bid.
It never sends anything to the server. Bids are read from the "paid you" messages you receive.

Target: Minecraft **1.21.11**, Java **21**, Fabric Loader 0.18.3, Fabric API 0.140.2+1.21.11 (see gradle.properties). Newer Fabric API builds for 1.21.11 also work: change `fabric_api_version`.

## Using it in game
| What | How |
|---|---|
| Open the setup screen | key **K**, or `/auctionhud` (also `/ahud`) |
| Show / hide the panel | key **J**, or `/auctionhud hud` |
| Preview the panel with fake bids | `/auctionhud test` |
| Stop the running auction | `/auctionhud stop` |
| Add a bid by hand (if a message is not detected) | `/auctionhud bid <player> <amount>` |
| Show status in chat | `/auctionhud status` |
| Hide the "SOLD" panel after the end | `/auctionhud clear` |

Setup screen fields: item (searchable grid with every item and its real texture), count, title (optional, e.g. "Base for sale"),
description, start price, worth, duration (`90`, `5m`, `1h30m`, `2:30`), minimum raise (0 = any higher bid),
anti-snipe seconds (a bid in the last N seconds resets the clock to N seconds).
Amounts accept `250k`, `1.5m`, `2b`, `$1,000,000`.

Selling a base: choose any item as the icon (a bed or a door looks nice), put "Base for sale" in Title and the coordinates / details in Description.

## How bids are detected
`config/auctionhud.json` has `paymentRegex`. The default matches messages that START with `<name> paid you $<amount>`
(for example `N0cn paid you $ 1.5K`). Only system messages are read, so players cannot fake a bid by typing in chat.
If the server words it differently, change the regex (needs the named groups `user` and `amount`) or use `/auctionhud bid`.

`bidMode`: `HIGHEST` = a bidder's bid is their biggest single payment, `CUMULATIVE` = all their payments added up.

## Where every file goes
```
auctionhud/
  build.gradle, gradle.properties, settings.gradle      <- project root
  .github/workflows/build.yml                           <- builds the jar on GitHub
  src/main/resources/fabric.mod.json                    <- mod id, entrypoint, versions
  src/main/resources/assets/auctionhud/lang/en_us.json  <- key binding names
  src/main/java/com/auctionhud/
     AuctionHudClient.java   entrypoint (keys, HUD, chat listener, commands)
     AuctionManager.java     running auction, timer, reads payment messages
     Auction.java            bid rules (unit tested)
     HudRenderer.java        the panel at the top of the screen
     SetupScreen.java        setup screen          ItemPickerScreen.java  item grid
     Commands.java           /auctionhud           ItemLookup.java        all items + names
     Money.java, Durations.java, PaymentParser.java, AuctionConfig.java, ConfigIO.java, Notify.java
```

## Build the jar
**Option A, no installs:** make a free GitHub repository, upload this folder, open the *Actions* tab, run **Build mod jar**,
download the artifact `auctionhud-jar` and put the `.jar` (not `-sources`) in your `mods` folder together with Fabric API.

**Option B, local:** generate a fresh 1.21.11 project at https://fabricmc.net/develop/template/ (this also gives you the Gradle wrapper),
copy `src/main/java/com/auctionhud`, `src/main/resources` into it and use the version numbers it gives you.
Then run `./gradlew build`; the jar is in `build/libs`.

## If the build fails
This code was written against the 1.21.11 API names (official Mojang names) from the Fabric docs but could not be compiled against the real game where it was written.
The most likely places for a wrong name are: `GuiGraphics.renderItem / drawString / renderOutline` (HudRenderer and the two screens), `KeyBindingHelper`,
`ClientCommandManager`, `ClientReceiveMessageEvents.GAME` and `SimpleSoundInstance.forUI(...)` in `Notify.java` (delete the sound line if it fails).
Send the first error lines to whoever helps you and it is usually a one-line fix.

## Server rules
Many servers (DonutSMP included) have rules about client mods. This mod only reads chat and draws a panel, but check the server's rules or ask staff before using it.
