# Big Blue's Revenge

A first-person co-op home defense game for 1–4 players, in the style of Call of Duty Nazi Zombies. Big Blue (a big redneck lady in a blue Sunday dress) wasn't invited to Thanksgiving. So she and her husband Gary send wave after wave of his cousins through the windows of Juice's house to steal his candy, his fresh herbs, and Molly's special bread. You play as Sam, Jack, Juice or Molly, each with their own power. Desktop game (Windows, Mac, Linux) built with libGDX. Play solo, with bots, or online with friends.

The house is textured and furnished with real CC0 3D models from Poly Haven and lit by a warm ceiling light in each room. Characters are cartoon cutouts until you drop a rigged `.glb` model into `assets/models/`. Then they become animated 3D characters. **[CHARACTERS.md](CHARACTERS.md)** walks through building Big Blue and Gary with Hunyuan3D (free AI image-to-3D) and Mixamo.

## How a game works

- **Start:** pick a character, a difficulty and any modifiers, then press START. The intro cutscene plays (about a minute; Space or click skips it): Big Blue isn't invited to Thanksgiving, her truck pulls up at 11:48 PM, she knocks twice and blows the front door off its hinges ("WHERE'S THE BREAD?!"), Gary gets stuck in the window while the cousins pour past him, and the four of you huddle up Left 4 Dead style: "It's gonna be a long night." Online, the game starts when everyone has skipped or after 72 seconds.
- **Waves:** each round, goons spawn in the yard, walk to a window, rip the boards off one at a time, climb in, and come for you. Kill every one to end the round. You get 9 seconds of quiet before the next one.
- **It never ends:** waves get bigger and enemies get tougher forever. Health goes up 100 per round until round 9, then 10% per round after that.
- **You lose when:**
  - every player is down or dead, or
  - Gary's crew carries off **all** of any one stash (Candy, Herbs, or Molly's Bread).
- **Stashes:** each starts at 100. Each cleared round restocks them by 10. A stash in a room that's still locked can't be stolen until you open that room.
- **Down, not out:** at 0 health you're down for 30 seconds. A teammate holds E on you for 3 seconds to revive you. If you bleed out, you come back next round with just the slingshot and no perks.
- **Points:** 10 per hit, 60 per kill, 100 per headshot kill, 130 per melee kill, 10 per board you nail back up (up to 500 a round), 150 per revive, 500 to everyone when a boss dies.

### The house

Six rooms. You start in the Living Room. Doors cost points; each one opens more windows (more ways in) along with more stuff to buy.

| Room | Door | What's in it |
| --- | --- | --- |
| Living Room | start | Nerf Blaster (1000), Slingshot ammo, Chia Pudding perk, Candy stash, Mystery Box (starting spot) |
| Kitchen | 750 | Super Soaker (1500), Herb Tea perk, Herbs stash |
| Upstairs Hall | 1000 | Paintball Marker (1250), Overnight Oats perk, Box spot |
| Garage | 1000 | Leaf Blower (1250), Potato Cannon (2500), Cold Brew perk, Box spot |
| Juice's Bedroom | 1250 | Third Pocket perk, Box spot |
| Molly's Bakery | 1500 | Molly's Oven (weapon upgrade), Molly's Bread stash |

Every room has 2 windows with 6 boards each. Hold E inside a window to board it back up. Shots go through the gaps between boards; enemies don't.

### Enemies

| Enemy | From round | What it does |
| --- | --- | --- |
| Cousin | 1 | One of Gary's cousins. Flannel, jeans, cap. Walks at first. From round 3 more and more of them run. |
| Sticky Fingers | 2 | Burglar with a sack. Ignores you, goes for the nearest stash, grabs 10, then runs for a window. Kill it before it gets out and the loot goes back. |
| Sugar Rush | 3 | Small, fast, fragile. |
| Blueberry Brute | 5 | 4x health, hits harder, rips boards off 3x faster. |
| **GARY** | 3, 8, 13... and every 10th | Big Blue's husband. Overalls, beer belly. Goes for the stash and steals 25 at a time. Drops a Black Friday when he dies. |
| **BIG BLUE** | 5, 10, 15... | The boss. Charges you in a straight line every few seconds (60 damage) and smashes boards fast. Drops a Costco Run when she dies. Leaf blowers and Molly's bread don't move her. |

Every 10th round is **the happy couple**: Big Blue and Gary show up together.

Boss health scales with the number of players. Big Blue and Gary show a health bar over their heads.

### The furniture

Every room is furnished: a couch, a TV on a console, a coffee table (the candy sits on it), a kitchen stove and counters, a dining table, a bookshelf and grandfather clock in the hall, Juice's bed and dresser, a covered car and shelves in the garage, and Molly's tiled bakery with a masonry oven. Big furniture blocks walking (yours and theirs) but not bullets. Molly's Oven is the big masonry heater in her bakery.

### Weapons

You carry 2 (3 with Third Pocket). Buying a gun you already have refills its ammo for half price. V swings the pool noodle (always on you).

| Weapon | Where | Cost | Notes |
| --- | --- | --- | --- |
| Slingshot | start, Living Room wall | ammo 300 | 8 shots, accurate |
| Nerf Blaster | Living Room wall | 1000 | Full auto |
| Super Soaker | Kitchen wall | 1500 | 8-pellet spread, short range |
| Paintball Marker | Hall wall | 1250 | Hits hard, goes through 3 enemies |
| Leaf Blower | Garage wall | 1250 | Short cone, pushes everything back |
| Potato Cannon | Garage wall | 2500 | Explodes. Don't fire it at your feet. |
| Turkey Launcher | Mystery Box | | Big explosion |
| Bug Zapper Ray | Mystery Box | | Lightning jumps to 4 more enemies |
| Glitter Cannon | Mystery Box | | Cone that stuns |

**Mystery Box (950):** a random gun. You have 9 seconds to take it (E). After 6–12 uses Big Blue scares it off: you get your points back and it moves to a box spot in another room.

**Molly's Oven (5000):** bakes the gun in your hands. "Baked" guns do double damage and carry 50% more ammo.

### Perks

Up to 4. You lose them all when you go down.

| Perk | Cost | Effect |
| --- | --- | --- |
| Chia Pudding | 2500 | 200 health instead of 100 |
| Overnight Oats | 2000 | Reload twice as fast |
| Herb Tea | 1500 | Revive teammates twice as fast. Playing alone (or last one standing), you get back up on your own, up to 3 times. |
| Cold Brew | 2000 | Shoot 33% faster |
| Third Pocket | 4000 | Carry a third weapon |

### Character powers (Q)

Each power recharges over time. Every kill knocks half a second off.

| Character | Power | Cooldown | What it does |
| --- | --- | --- | --- |
| Sam | Robot Buddy | 45 s | Drops an AI turret that auto-shoots the nearest enemy for 15 seconds |
| Jack | Yuri Unleashed | 35 s | Yuri the Russian blue darts to the 6 nearest enemies, claws each one hard and stuns it for 2 seconds |
| Juice | P.A. On Duty | 40 s | Heals everyone within 12 m to full, revives anyone down in range, and triples regen for 10 seconds |
| Molly | Fresh Loaf | 40 s | Throws her bread. Every enemy within 14 m drops what it's doing and goes for the loaf. After 6 seconds it explodes. |

Power damage scales with the round, so powers stay useful late.

### Traps

Put down at your feet, up to 8 in the house at once.

| Key | Trap | Cost | Effect |
| --- | --- | --- | --- |
| T | Lego Floor | 400 | 3x3 m patch. Enemies on it slow to a crawl and take damage. Lasts 45 s. |
| G | Mousetrap XL | 750 | Kills the first normal enemy that steps on it. Takes a quarter of a boss's health. |

### Power-ups

Killed enemies sometimes drop one (up to 4 a round). They blink out after 25 seconds.

| Drop | Effect |
| --- | --- |
| Costco Run | Max ammo for everyone |
| Grandma's Slipper | One-hit kills for 25 s (not bosses) |
| Black Friday | Double points for 25 s |
| Air Fryer | Kills every enemy on the map (not bosses), +400 each |
| Home Depot Haul | Every window fully boarded, +200 each |

### Difficulty and modifiers

| Difficulty | Enemy health | Enemy damage |
| --- | --- | --- |
| Easy | 70% | 60% |
| Normal | 100% | 100% |
| Hard | 130% | 140% |
| Nightmare | 160% | 200%, and everyone runs from round 1 |

| Modifier | Effect |
| --- | --- |
| Sprint Week | Every goon runs from round 1 |
| Glass House | Windows break twice as fast |
| Moon Bounce | Low gravity |
| Stingy | Half points |
| Black Friday | Double points all game |

## Controls

| Key | What it does |
| --- | --- |
| WASD / mouse | Move / look |
| Left click | Shoot |
| Right click | Zoom in |
| Space | Jump (and skip the cutscene) |
| Shift | Sprint |
| E (tap) | Buy / open door / Mystery Box / take box gun |
| E (hold) | Board up a window / revive a teammate |
| R | Reload |
| 1, 2, 3 / mouse wheel / X | Switch weapon |
| V or middle click | Pool noodle melee |
| Q | Character power |
| T / G | Lego trap / Mousetrap XL |
| Tab | Scoreboard |
| Esc | Pause |
| F11 | Fullscreen |

The HUD has a minimap (top right): red dots are enemies, window colours go from green (fully boarded) to red (open), coloured squares are perk machines, the blue square is the Mystery Box, the orange one is Molly's Oven.

## 3D characters

See **[CHARACTERS.md](CHARACTERS.md)**. In short: make a full-body A-pose picture, turn it into a textured model with Hunyuan3D (20 free a day), clean it up in Blender, rig and animate it on Mixamo, name the animations `idle`, `walk`, `run`, `attack`, `death`, and export `bigblue.glb` (or `gary.glb`, `goon.glb`...) into `assets/models/`. The game scales it to the right height, turns it to face where it's walking, and picks the animation from what it's doing. Anything without a model stays a cartoon cutout.

## Voices

The intro cutscene plays voice lines from `assets/voice/` when they're there, and shows only subtitles when they're not. **[VOICES.md](VOICES.md)** has the full script with file names, how to record the four of you on a phone, and how to make Big Blue and Gary with free AI voices.

## Putting your faces in

Drop photos into `assets/faces/` (or a `faces/` folder next to the jar):

| File | Who |
| --- | --- |
| `sam.png` | Sam |
| `jack.png` | Jack |
| `juice.png` | Juice |
| `molly.png` | Molly |
| `gary.png` | Gary (optional) |
| `bigblue.png` | Big Blue (optional; goes on his body sprite) |

`.jpg` works too. Any size. The game crops the middle square, rounds it, punches up the colour a little and adds the black outline so it sits with the cartoon art. The photos show up on character select, the HUD portrait, the scoreboard, the cutscene, and on the body sprites your friends see. Without a photo you get a drawn cartoon face.

## Playing online

Two ways. Either way, everyone runs the same jar.

### Option 1: a server on Fly.io (recommended)

**How the lobby works:**
- The first person to connect is the **lobby leader**. The leader picks difficulty and modifiers, adds or removes bots, presses START, and presses Play Again at the end.
- Everyone picks their own character.
- One game at a time. If someone tries to join a game already running, they're told so.
- If you drop mid-game, a bot takes over your character for the rest of the game.
- When everyone leaves, the server resets for the next group.

**Deploy it (one time).** From the project folder:

1. **Install the Fly command-line tool.** Windows, in PowerShell: `pwsh -Command "iwr https://fly.io/install.ps1 -useb | iex"` (use `powershell` if `pwsh` isn't found). Mac or Linux: `curl -L https://fly.io/install.sh | sh`
2. **Sign in:** `fly auth login`
3. **Pick an app name** and put it on the `app = ` line in `fly.toml`. It ships as `bigblues-revenge-sam`. Then: `fly apps create bigblues-revenge-sam`
4. **Deploy with exactly one machine:** `fly deploy --ha=false`. Two machines would split players across two servers.
5. **Check the addresses:** `fly ips list`. You want IPv6 and a **shared** IPv4. If there's no v4, run `fly ips allocate-v4 --shared`.
6. **Play.** Everyone clicks **Join Online Game** and types `bigblues-revenge-sam.fly.dev:7777`. The first join after the server has been asleep takes a few seconds.

**Why TLS:** Fly's free shared IPv4 only accepts non-web ports when Fly handles the encryption, so `fly.toml` turns on Fly's TLS handler for port 7777 and the game encrypts automatically for any `.fly.dev` address. Type `tls://address` or `tcp://address` to force one or the other.

**Day to day:**
- `fly logs` shows joins, leaves and resets.
- `fly status` shows whether the machine is running or asleep.
- After changing game code, `fly deploy --ha=false` again and send everyone the new jar. Mismatched versions refuse to connect and say so.

**Auto-deploy from GitHub (optional):** `.github/workflows/fly-deploy.yml` redeploys when you push to `main`. One-time setup: `fly tokens create deploy`, then save the output as a repo secret named `FLY_API_TOKEN`.

**Running the server anywhere else:** `gradlew core:serverJar` builds `core/build/libs/BigBluesRevenge-server.jar`. Run it with `java -jar BigBluesRevenge-server.jar` (port 7777, or a port argument, or the `PORT` environment variable). It needs no graphics. The desktop jar can also do it: `java -jar BigBluesRevenge.jar --server`.

### Option 2: host from your own PC

1. **Host:** click **Host Online Game**. You're the lobby leader.
2. **Friends:** click **Join Online Game** and type the host's address with `:7777`. Same Wi-Fi: the host's `192.168...` address. Over the internet: Tailscale (`100.x` address) or forward TCP port 7777 on the router.

Windows asks whether to let Java through the firewall the first time. Allow it.

### How it works

The host (the Fly server or your PC) runs the real game and the bots at 60 ticks a second. Each player sends their keys and mouse angle 60 times a second; the host sends the whole game state back 30 times a second, along with everything that happened (shots, kills, boards breaking) so every screen plays the same sounds and effects. Your own camera turns locally so aiming never lags. Other players and enemies are smoothed between updates.

### About playing in a browser

This version is desktop-only, online included: everyone needs the jar. libGDX can build a browser version, but it uses a different backend (TeaVM or GWT), browsers can't open the raw TCP connection the server uses, and the photo loading and threading here would need to be redone. It's a separate project, listed below.

## Credits

Furniture and textures: [Poly Haven](https://polyhaven.com), CC0. 3D model loading and PBR shading: [gdx-gltf](https://github.com/mgsx-dev/gdx-gltf) (Apache 2.0).

## Running it

You need Java 17 or newer (Android Studio and IntelliJ both include one).

**Easiest:** double-click `Play Big Blues Revenge.bat`. It rebuilds the game every time you launch it (a minute or two the first time, a few seconds after that), so pulling new code from GitHub and double-clicking always runs the newest version.

**From a terminal**, in the project folder:

```
gradlew lwjgl3:run
```

**One file to share:**

```
gradlew lwjgl3:dist
java -jar lwjgl3/build/libs/BigBluesRevenge.jar
```

The jar has everything inside it. Put a `faces/` folder next to it for photos.

**Debug flags:** `--solo` (straight into a game), `--setup` (straight to solo setup), `--autoplay` (a bot plays for you), `--char 0..3` (Sam, Jack, Juice, Molly), `--shot file.png 30` (screenshot after 30 seconds, then quit), `--server [port]`.

## Settings

Sound effects volume, music on/off, music volume, mouse sensitivity, field of view, invert Y, fullscreen, FPS counter, intro cutscene on/off, and your name. Saved between runs, along with your best round and best kill count.

## Project layout

```
core/      all game code, plus the dedicated server
lwjgl3/    desktop launcher and the runnable-jar build
assets/    sfx/ and music/ (generated), fonts/ (DejaVu Sans Bold, free licence), faces/ (your photos),
           props/ + textures/ (Poly Haven furniture and textures, CC0), models/ (your rigged .glb characters)
tools/     make_sfx.py (synthesizes every sound and the three music loops),
           fetch_house_assets.py (re-downloads the furniture and textures from Poly Haven)
CHARACTERS.md   how to build the 3D characters
VOICES.md       the voice-line script and how to record it
Dockerfile, fly.toml, .github/workflows/fly-deploy.yml   the Fly.io server
Play Big Blues Revenge.bat
```

| File | What it does |
| --- | --- |
| `House.java` | All the rules as plain Java at a fixed 60 ticks a second: the house grid, doors, windows and boards, waves, enemy pathing (flow fields), weapons, Mystery Box, perks, oven, traps, powers, power-ups, stashes and stealing, downs and revives. Draws nothing. Writes and reads its own network snapshot. |
| `Bot.java` | Fills in the same input a player would: aims, shoots, backs away, reloads, boards windows, revives, buys doors, guns, perks and the box, uses its power. `skill` 0–1 sets aim and reaction. |
| `Net.java` | The host: socket server, 60 Hz tick, 30 Hz snapshots, lobby commands, leader, bot takeover on drop-out, reset when empty. |
| `Session.java` | `Local` (rules in-process, for solo and bots) and `Remote` (socket client; TLS for `.fly.dev`). |
| `Server.java` | Headless server entry point for Fly. |
| `BigBlue.java` | Title, settings, join, how-to, lobby, the intro cutscene, the first-person renderer (PBR shader from gdx-gltf, moonlight plus one point light per room), animated characters (`Actor`: facing, clip choice, death-then-sink), the 2D weapon in your hands, HUD, minimap, banners, scoreboard, pause and game over. |
| `Art.java` | Builds the cartoon sprites in code (a black outline pass under the colour pass), loads and rounds the face photos, builds the textured house (one mesh per material, UVs in metres so textures tile), loads the Poly Haven furniture, and loads rigged `.glb` characters with their animation list. |
| `Sfx.java` | Sounds with distance falloff and stereo pan, repeat throttling, music crossfades. Keeps running with no audio device. |
| `Save.java` | Settings and best scores. |
| `Sim.java` | Headless balance run with bots. |
| `NetTest.java` | Scratch check of the online path (`gradlew core:nettest`). |

## How events reach the screen

`House` never plays a sound. When something happens it adds an `Event` (type, a number, and a position) to a list. Locally the screen reads that list every frame. Online, the host bundles the events with each snapshot. `BigBlue.handleEvents()` turns each one into a sound (positioned in stereo), particles, a banner, a points popup or screen shake.

## Tuning

All the feel numbers are constants at the top of `House.java`:

- Movement: `WALK`, `SPRINT`, `JUMP_V`, `GRAVITY`
- Players: `MAX_HP`, `CHIA_HP`, `REGEN_DELAY`, `REGEN`, `BLEED`, `REVIVE_TIME`, `IFRAMES`
- Windows: `BOARDS`, `TEAR_TIME`, `REPAIR_TIME`
- Enemies: `BASE_HIT`, `ATTACK_CD`, and the per-type `E_HPM` (health multiplier), `E_HIT`, `E_STEAL` arrays. Speeds are in `updateSpawning()`.
- Weapons: the `W_` arrays (damage, fire rate, mag, reserve, spread, range, pierce, splash). Box odds: `BOX_POOL`.
- Wave size: `startRound()`. Health per round: `baseHp()`.
- Prices: `W_COST`, `PERK_COST`, `BOX_COST`, `OVEN_COST`, `LEGO_COST`, `MOUSE_COST`, door costs in `buildMap()`.
- Cutscene lines and timing: the `beats` array in `BigBlue.java`.
- Lighting: `AMBIENT`, `MOON` and `ROOM_LIGHT` in `BigBlue.java`, light positions in `Art.LIGHTS`, wall tints in `Art.WALL_TINT`.
- Furniture: the `buildProps()` list in `House.java` (model, position, rotation, scale, which cells it blocks).
- Character heights and facing: `assets/models/models.properties`.
- Sounds: edit `tools/make_sfx.py` and run it (needs numpy and scipy), or drop your own `.wav` with the same name into `assets/sfx/` or `assets/music/`.

## Last balance run

`gradlew core:sim -Pruns=20`, bots only, Normal unless noted:

| Setup | Average round reached | Best | How games ended |
| --- | --- | --- | --- |
| Solo player who never shoots | 1 | 1 | wiped |
| Solo bot, skill 0.5 | 4.2 | 6 | wiped |
| Solo bot, skill 0.9 | 6.8 | 14 | wiped |
| Solo bot, skill 0.9, Easy | 8.2 | 14 | wiped |
| 4 bots, skill 0.8 | 13.5 | 20 | 8 wiped, 2 lost the Candy |
| 4 bots, skill 0.8, Hard | 10.7 | 15 | 6 wiped, 4 lost the Candy |

The bots are weaker than people: they don't use traps well, rarely use the oven, and get cornered when they run out of ammo. Tune from actual play.

## Not in this version

- A browser version (see above)
- The 3D character models themselves: the game loads them, and [CHARACTERS.md](CHARACTERS.md) is how to make them
- Shadows (the lights don't cast shadows yet)
- Normal maps on the furniture (the shader needs tangents the Poly Haven files don't include)
- Wall-buy chalk drawings (wall buys are coloured panels; the prompt says what they are)
- Rejoining your seat after a drop-out
- Chat
