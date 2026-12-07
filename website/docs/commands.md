---
sidebar_position: 3
---

# Commands

## info

### world ticking_order

`/info world ticking_order`

Show the ticking order of current dimensions in the game

### world weather

`/info world weather`

Show weather properties of the world and organize it into a nice weather forecast

### server entity_id_counter

`/info server entity_id_counter`

Show the current value of the entity ID counter (`net.minecraft.world.entity.Entity#ENTITY_COUNTER`) of the server

### server server_tick_counter

`/info server server_tick_counter`

Show the current value of the server tick counter (`net.minecraft.server.MinecraftServer#getTickCount`) of the server


## lifetime

A tracker to track lifetime and spawn / removal reasons from all newly spawned and dead entities

This tracker is mostly used to debug mobfarms. It aims to track the process from mob starting affecting the mobcap to mob being removed from the mobcap. The spawning tracking part of it doesn't cover every kind of mob spawning reasons

Other than being removed from the world, if a mob becomes persistent for the first time like nametagged or item pickup, it will be marked as removal too. If a mob doesn't count towards the mobcap when it spawns, it will not be tracked

This tracker also tracks lifetime of items and xp orbs from mob and block drops as an additional functionality. Note that it doesn't track all item / xp orb spawning, so you'd better have a test before actually using it

Adding a `realtime` suffix to the command will turn the rate result from in-game time based to realtime based

Check rule [lifeTimeTrackerConsidersMobcap](rules.md#lifetimetrackerconsidersmobcap) for switching the strategy with mobs that don't count towards mobcap

### tracking

`/lifetime tracking [<start|stop|restart>]`

Control the lifetime tracker

Tracked entity types:
- All kinds of mob (MobEntity) which count towards mobcap or rule [lifeTimeTrackerConsidersMobcap](rules.md#lifetimetrackerconsidersmobcap) is false
- Item Entity
- Experience Orb Entity
- Vehicles, including minecarts and boats (and their variants)

Tracked entity spawn reasons
- Block drop (item only)
- Breeding
- `/summon` command
- Dropped from container (item only)
- Dispensed by block
- Spawned by item
- Jockey
- Jockey mount
- Natural spawning
- Enderman placed down a block (1.16+). Requires rule [lifeTimeTrackerConsidersMobcap](rules.md#lifetimetrackerconsidersmobcap) being set to true
- Player login (for its vehicle)
- Nether portal pigman spawning
- Spawned in raid as raider
- Slime division
- Spawned by spawner
- Be summoned by entity or block
- Dismounts from a vehicle (1.16+). Requires rule [lifeTimeTrackerConsidersMobcap](rules.md#lifetimetrackerconsidersmobcap) being set to true
- Zombie Reinforce
- Mob drop (item and xp orb only)
- Mob throw (item only)
- Mob conversion
- Status effect (e.g. oozing and infested in mc1.20.5+)
- Trans-dimension

Note that only entities that have been tracked spawning will be counted to the statistic

Tracked entity removal reasons
- Despawn, including immediately despawn, random despawn, difficulty despawn and timeout despawn
- Self-exploded (e.g. creeper)
- Collected up by hopper or hopper minecart (item only)
- Entity merged (item and xp orb only)
- Becomes persistent. Requires rule [lifeTimeTrackerConsidersMobcap](rules.md#lifetimetrackerconsidersmobcap) being set to true
- Enderman picked up a block (1.16+). Requires rule [lifeTimeTrackerConsidersMobcap](rules.md#lifetimetrackerconsidersmobcap) being set to true
- Player logout (for its vehicle)
- Rides on a vehicle (1.16+). Requires rule [lifeTimeTrackerConsidersMobcap](rules.md#lifetimetrackerconsidersmobcap) being set to true
- Entering void
- Picked up by player or mob (item and xp orb only)
- Mob conversion
- Damaged to death
- Trans-dimension
- Other (anything else not in the list). If some other important reason is not tracked, feel free to make a feature request issue

The definition of lifetime is: **The amount of spawning stage passing between entity spawning and entity removal**, in other words, how many gameticks does the entity counts towards mobcap. Technically the injection point for the passing spawning stage counter increment is right before the world recalculating the mobcap

Statistics are sorted by the proportion of the amount

### \<entity_type\>

`/lifetime <entity_type> [<lifetime|removal|spawning>]`

Show the detail statistic of specific entity type. You can specify which part of the statistic will be output

For example, `/lifetime creeper` shows all statistic of creeper in detail, and `/lifetime creeper removal` only shows removal statistic of creeper in detail

### filter

```
/lifetime filter <entity_type> set <entity_selector>
/lifetime filter <entity_type> set <entity_selector> [<entity_selector2> [<entity_selector3> [<entity_selector4> ...]]]
/lifetime filter <entity_type> clear
```

Set an entity filter for given entity type. Use `global` as the `<entity_type>` to set filter globally

Entities need to be accepted by the related filter to be record by the lifetime tracker

Filter is input as an `@e` style Minecraft entity selector. e.g. `@e[distance=..100,nbt={Item:{id:"minecraft:oak_sapling"}}]`

Supports passing multiple `<entity_selector>` parameters (up to 16). An entity passes the filter if it matches any entity selector.
In other words, the relationship between multiple entity selectors is OR

Use `/lifetime filter` to display current activated filters

### recorder

Lifetime Data Recorder: writes spawn/removal events of every entity into files for later statistical analysis

| Command                      | Effect                                                                                                       |
|------------------------------|--------------------------------------------------------------------------------------------------------------|
| `/lifetime recorder`         | Shows the status of the data recorder                                                                        |
| `/lifetime recorder status`  | Same as above                                                                                                |
| `/lifetime recorder reload`  | Reload the recorder configuration file. Recording-related settings take effect after restarting the recorder |
| `/lifetime recorder enable`  | Enable the data recorder and update the config                                                               |
| `/lifetime recorder disable` | Disable the data recorder and update the config                                                              |

Once the data recorder is enabled, recording will only begin the next time lifetime tracking (`/lifetime tracking`) starts

Recording stops when lifetime tracking is stopped or when the data recorder is disabled

:::note

Since the Lifetime Data Recorder writes files to the server, only the server owner has permission to operate it by default.  
To loosen the permission restriction, you can adjust it in the configuration file

:::

Config file path: `config/carpettisaddition/lifetime/recorder_config.json`

Default config with explanations:

```json
{
  // Whether the lifetime data recorder is enabled
  // Can be toggled via `/lifetime recorder [enable|disable]`
  "enabled": false,  
  
  // Extra permission level required to use `/lifetime recorder` commands
  "requiredPermissionLevel": 4,  // Minimum permission level required
  "consoleOrSinglePlayerOwnerOnly": true,  // If true, only the server console or singleplayer owner can use it
  
  // Recording output settings
  "outputDirectory": "config/carpettisaddition/lifetime/records",  // Output folder
  "maxOutputRecordCount": -1,       // Max record count per file. Recording pauses once exceeded. <=0 means unlimited
  "maxOutputFileBytes": 104857600,  // Max size per file (bytes). Recording pauses once exceeded. <=0 means unlimited
  "maxTotalOutputFileCount": 500,         // Max number of record files in the folder. No new records once exceeded. <=0 means unlimited
  "maxTotalOutputFileBytes": 1073741824,  // Max total size of record files in the folder. No new records once exceeded. <=0 means unlimited
  
  // Recording detail settings
  "sampleRate": 1.0  // Sampling rate, a real number between 0 and 1
}
```

Output files are named as `rec_${yyyyMMddHHmmss}_${id}.jsonl`, e.g. `rec_20250818015654_1.jsonl`.
The format is JSON Lines (jsonl), with each line representing one record

JSON field description:

```json
{
  // Server info
  "serverTick": 704,   // MinecraftServer tick counter
  "gameTime": 483897,  // Game time of the Overworld
  
  // Event info
  "eventType": "removal",  // Event category: "spawning" or "removal"
  "eventId": "death",      // Specific event type (spawn reason / removal reason)
  "eventPosition": [156.55, 80.0, 567.45],  // Position where the event occurred (usually same as entity position)
  "eventData": {  // Extra data for the event; fields depend on event type, may be empty
    "damageSource": "player"  // e.g. for a "death" event, records the damage source
  },
  
  // Entity info
  "entityType": "minecraft:llama",  // Entity type
  "entityId": 159,  // Entity ID (network ID)
  "entityUuid": "9503642c-2d5f-4a27-9b91-c09853538397",  // Entity UUID
  "entityPosition": [156.55, 80.0, 567.45],  // Entity position
  "entityDimension": "minecraft:overworld",  // Entity dimension
  "entityLifetime": 190  // Entity lifetime (ticks)
}
```


## manipulate

Manipulate the world

### block

Manipulate blocks in the world

You can use the rule [manipulateBlockLimit](rules.md#manipulateblocklimit) to alternative the maximum amount of affected blocks

`/manipulate block <from> <to> [actions]`, where `<from>` and `<to>` are block positions consisting of `<x> <y> <z>`

#### execute

`/manipulate block <from> <to> execute [what]`

Execute a given game logic on the target block immediately

| Command                                                           | What to execute                | Include fluid |
|-------------------------------------------------------------------|--------------------------------|---------------|
| `/manipulate block <from> <to> execute block_event <type> <data>` | block event                    | ❌             |
| `/manipulate block <from> <to> execute precipitation_tick`        | precipitation tick (rain tick) | ❌             |
| `/manipulate block <from> <to> execute random_tick`               | random tick                    | ✔️            |
| `/manipulate block <from> <to> execute tile_tick`                 | tile tick                      | ✔️            |

If you need to schedule execution rather than execute immediately, you can take a look at the `/manipulate container` command

#### emit

`/manipulate block <from> <to> emit [what]`

Emit events like updates on given blocks immediately

| Command                                                 | What to emit      |
|---------------------------------------------------------|-------------------|
| `/manipulate block <from> <to> emit block_update`       | block update (NC) |
| `/manipulate block <from> <to> emit state_update`       | state update (PP) |
| `/manipulate block <from> <to> emit light_update`       | light update      |

### chunk

Manipulate chunks in the world

#### erase

Erase the given chunks, voiding them into a perimeter condition

:::danger

This action cannot be undone. Please back up and think twice before execute

:::

What it will erase:

- Blocks
- Entities
- Tile entities
- Block events
- Lighting

What it will not affect:

- Structures

| Command                                               | Effect                                                             |
|-------------------------------------------------------|--------------------------------------------------------------------|
| `/manipulate chunk erase current`                     | Erase the current chunk you are in                                 |
| `/manipulate chunk erase square\|chebyshev <radius>`  | Erase chunks in the given range (chebyshev distance)               |
| `/manipulate chunk erase circle\|euclidean  <radius>` | Erase chunks in the given range (euclidean distance)               |
| `/manipulate chunk erase at <chunkX> <chunkZ>`        | Erase the chunk at given position, the given chunk needs be loaded |

#### relight

Recalculate the lighting for the given chunk. This will trigger lighting updates for all blocks within the chunk

:::note

Currently, this command is achieved by checking lighting at all block positions inside given chunks, which is not that efficient

:::

| Command                                                 | Effect                                                               |
|---------------------------------------------------------|----------------------------------------------------------------------|
| `/manipulate chunk relight`                             | The same as `/manipulate chunk relight current`                      |
| `/manipulate chunk relight current`                     | Relight the current chunk you are in                                 |
| `/manipulate chunk relight square\|chebyshev <radius>`  | Relight chunks in the given range (chebyshev distance)               |
| `/manipulate chunk relight circle\|euclidean  <radius>` | Relight chunks in the given range (euclidean distance)               |
| `/manipulate chunk relight at <chunkX> <chunkZ>`        | Relight the chunk at given position, the given chunk needs be loaded |

#### inhabitedTime

Query or modify the inhabited time of the given chunks, in game ticks.

`<ticks>` must be a non-negative integer. `<deltaTicks>` can be positive or negative. `query` reports the minimum, maximum, and average value of the selected chunks, while `add` also reports the updated statistics after applying the delta.

| Command                                                     | Effect                                                          |
|-------------------------------------------------------------|-----------------------------------------------------------------|
| `/manipulate chunk inhabitedTime query <target>`            | Query the inhabited time of the target chunks                   |
| `/manipulate chunk inhabitedTime set <ticks> <target>`      | Set the inhabited time of the target chunks                     |
| `/manipulate chunk inhabitedTime add <deltaTicks> <target>` | Add to or subtract from the inhabited time of the target chunks |

`<target>` can be one of:

| Target                       | Effect                                                                  |
|------------------------------|-------------------------------------------------------------------------|
| `current`                    | The current chunk you are in                                            |
| `square\|chebyshev <radius>` | Chunks in the given range (chebyshev distance), radius from 0 to 32     |
| `circle\|euclidean <radius>` | Chunks in the given range (euclidean distance), radius from 0 to 32     |
| `at <chunkX> <chunkZ>`       | The chunk at the given position, the given chunk needs to be loaded     |


### container

`/manipulate container`

Manipulate data structure containers of the world, including:

| Container name            | Command prefix | Support operations                                                   |
|---------------------------|----------------|----------------------------------------------------------------------|
| Entity list               | `entity`       | reverting, shuffling                                                 |
| Tickable tile entity list | `tileentity`   | reverting, shuffling, query overall / specified position information |
| Tile tick queue           | `tiletick`     | add item, remove items at position                                   |
| Block event queue         | `blockevent`   | add item, remove items at position                                   |

Command lists:

```
/manipulate container entity [revert|shuffle]
/manipulate container tileentity [query|revert|shuffle|statistic]
/manipulate container tiletick add <pos> <block> <delay> [<priority>]
/manipulate container tiletick remove <pos>
/manipulate container blockevent add <pos> <block> <type> <data>
/manipulate container blockevent remove <pos>
```

### entity

Manipulate target entities

`/manipulate entity <entity_selector> [actions]`

Command lists:

Set / Clear target entities custom name

```
/manipulate entity <target> rename <name_text>
/manipulate entity <target> rename clear
```

Query / Set target entities persistent tag state

```
/manipulate entity <target> persistent
/manipulate entity <target> persistent <state>
```

Target entities vehicle logic control

```
/manipulate entity <target> mount <vehicle>
/manipulate entity <target> dismount
```

Target entities velocity logic control. `nan` and `inf` can be used as the velocity values

```
/manipulate entity <target> velocity [add|set] <x> <y> <z>
```

### server

Manipulate the server

#### entity_id_counter

Manipulate the entity ID counter

| Command                                               | Effect                                                  |
|-------------------------------------------------------|---------------------------------------------------------|
| `/manipulate server entity_id_counter`                | The same as `/manipulate server entity_id_counter show` |
| `/manipulate server entity_id_counter query <entity>` | Show the entity ID of the given entity                  |
| `/manipulate server entity_id_counter show`           | Show the current value of the entity ID counter         |
| `/manipulate server entity_id_counter set <value>`    | Set the entity ID counter to the given value            |
| `/manipulate server entity_id_counter add <delta>`    | Add given delta to the entity ID counter                |


## possession

:::info

Beta feature

:::

Take direct control of an online Carpet fake player within your current login session using a vanilla client, with no client-side mod required

Unlike Carpet's `/player <name> shadow`, both your own character and the fake player remain in the world throughout possession. Your original character stays in place and continues ticking on the server, and detaching returns you to its current state

Access to these commands is controlled by rule [commandPossession](rules.md#commandpossession), which defaults to `ops`

### attach

```
/possession attach <name>
/player <name> attach
```

Start controlling the specified online Carpet fake player

- Tab completion for `/possession attach` lists online Carpet fake players
- `/player <name> attach` performs the same operation, and also requires permission to use Carpet's `/player` command

Preconditions:

- You must be a real player and not already attached
- You must not be driving a controllable vehicle such as a boat or horse. Riding as a passenger, such as in a minecart, is allowed
- The target must be an online Carpet fake player that is not already possessed by another player
- Both you and the target fake player must be alive
- The target fake player must not have OP status or a higher vanilla permission level than you

### detach

```
/possession detach
```

Stop controlling the fake player and return to your own character

If you lose permission to run `/possession` while attached, disconnecting from the server will also safely detach you

### Behavior During Possession

While attached, gameplay actions belong to the fake player's body while account identity stays with your login account:

| Category | Belongs To | Details |
| --- | --- | --- |
| Movement & world interaction | Fake player | Movement, view and chunk loading, inventory, containers, block and entity interaction, game mode, health, and riding all use the fake player. Its Carpet Action Pack is paused while controlled |
| Chat, commands & permissions | Login account | Public and private chat, command execution and tab completion, and permission checks all belong to your login account. `@s` and default command position still refer to your original character |
| Client settings & HUD | Login account | Language, view distance, chat options, and skin settings apply to your login account, while the fake player keeps its own main hand and skin layers. Carpet `/log` subscriptions and HUD also follow your login account |
| Original character | Remains in world | Stays in place and continues ticking on the server, so it can still take damage or fall. Its state changes do not overwrite what you see while controlling the fake player |

### Automatic Detach

Possession ends automatically and restores control to your own character in the following situations:

- The possessed fake player dies or is removed by Carpet, such as via `/player <name> kill`
- Your original character dies
- Either your original character or the possessed fake player enters the End exit portal
- Your client disconnects, either player is targeted by `/kick`, or the server shuts down

### Notes

- `/transfer` (1.20.5+): A real player who is attached or still switching must detach before being transferred. Targeting a possessed fake player leaves both the fake player and the operator on the server, matching normal Carpet fake player behavior
- `/speedtest`: Any ongoing speed test is aborted when attaching, and speed tests cannot be started while attached
- `F3+F4` and `F3+N` game mode shortcuts: In MC \<= 1.21.5, these shortcuts change your original character's game mode. In MC >= 1.21.6, they change the possessed fake player's game mode while still checking your account permissions. Typing `/gamemode` manually always targets your login account
- Switch-time message buffer (1.20.2+): During the brief switch on attach or detach, up to 256 messages and updates are buffered in order. If the buffer overflows, excess chat or system messages are dropped and a warning reports the missed count and switch duration once you return to play

### Compatibility

:::warning

Possession is designed for vanilla and Carpet environments and does not guarantee full third-party mod feature parity while attached

:::

What is covered:

- Permission safety: prevents vertical privilege escalation via high-permission fake players across vanilla permissions and common permission APIs such as Fabric Permissions API and LuckPerms
- Proxies and cross-version setups: tested with common deployments including Velocity, ViaVersion / ViaBackwards, and No Chat Reports
- Stability: avoids server-side session leaks across switches and prevents unfinished pre-switch actions from executing on the new character

Outside of these guarantees, third-party mods may show stale caches or split state during possession, such as outdated client HUD or structure overlays, separate WorldEdit wand and command sessions, or proximity voice remaining at your original character. These normally recover after detaching or reconnecting

### Known Issues

The following issues are currently known:

| Issue | Affected Versions | Details |
| --- | --- | --- |
| World loading screen appears | All | On attach or detach, the vanilla client rebuilds the local player and briefly shows a world loading screen |
| Invisible teammates follow original team | All | If your original character and the fake player are on different teams, the client still uses your original character's team to decide whether invisible teammates are visible. Friendly fire and the Tab list still follow the fake player's team |
| Own chat messages get hidden | >= 1.16.4 | If a player enables social hiding, friends-only chat, or restricted chat, the client may hide messages that player sends while attached. Other players still see those messages normally |
| Disconnect screen loses kick reason | >= 1.20.2 | If an attached player is kicked with `/kick`, the client disconnect screen may only show `IOException` instead of the kick reason |
| Rapid switches occasionally disconnect | 1.20.2–1.21.1 | On online-mode servers, if a player switches repeatedly in quick succession, the vanilla client may trigger bug [MC-272506](https://bugs.mojang.com/browse/MC-272506) and disconnect. Normal play resumes after the player reconnects |
| Chat history gets cleared | 1.20.2–1.20.4 | On attach or detach, the vanilla client clears existing messages in the chat box |
| Delayed chat causes disconnect | 1.19.4–1.20.1 | On online-mode servers, if the client has chat delay enabled and player chat messages are still queued before a switch, those messages appear after the switch. If the player sends chat after they appear, signature validation fails and disconnects the player. Reconnecting restores normal chat |
| Statistics screen keeps stale values | \<= 1.20.1 | After switching, zero-value entries on the Statistics screen may still show values from the previous character. This is display-only, and the screen refreshes after the player reconnects |


## speedtest

Test the network connection between the client and the server, including download / upload speed, and average ping

### help

```
/speedtest
```

Show some information of speed test command, including:

- A simple command description
- The current maximum test size
- The client support status

### download

```
/speedtest download [<size_mib>]
```

Test the download speed, i.e. traffic from the server to the client

Arguments:

- `size_mib`: The amount of speed test traffic. Unit: MiB. Default: 10

### upload

```
/speedtest upload [<size_mib>]
```

Test the upload speed, i.e. traffic from the client to the server

Arguments:

- `size_mib`: The amount of speed test traffic. Unit: MiB. Default: 10

### ping

```
/speedtest ping [<count>] [<interval>]
```

Test the ping between the server and the client for given amount of rounds

The server will send a ping to the client, then the client will send a pong back to the server. 
Then the ping for this round is the time interval between the server sending ping and receiving pong

Arguments:

- `count`: The amount of ping test rounds. Default: 3
- `interval`: The minimum interval between 2 pings. Unit: second. Default: 1

### abort

```
/speedtest abort
```

Abort the current ongoing test (download, upload or ping)


## raid

### list

`/raid list [<full>]`

List information of all current raids

### tracking

`/raid tracking [<start|stop|restart|realtime>]`

Start a raid tracking to gather statistics from ongoing raids


## raycast

`/raycast block <x1> <y1> <z1> <x2> <y2> <z2> [<shapeMode>] [<fluidMode>]`

Perform a block raycast from (x1, y1, z1) to (x2, y2, z2) with given shape mode and fluid mode, then show the raycast result

Argument `<shapeMode>` and `<fluidMode>` are optional. See below for their default values

Shape mode (see `net.minecraft.world.RaycastContext.ShapeType`):

- `collider` (default value)
- `outline`
- `visual` (mc1.16+)
- `falldamage_resetting` (mc1.18.2 ~ 26.3)

Fluid mode (see `net.minecraft.world.RaycastContext.FluidHandling`):

- `none` (default value)
- `source_only`
- `any`
- `water` (mc1.18.2+)

**WARNING**: Raycast between 2 coordinate that are too far apart might cause unexpected chunk loading


## refresh

### inventory

`/refresh inventory`: Refresh your inventory

`/refresh inventory <players>`: Refresh selected players' inventory. Requires permission level 2

### chunk

`/refresh chunk`: The same as `/refresh chunk current`

`/refresh chunk current`: Refresh the current chunk you are in

`/refresh chunk all`: Refresh all chunks within your view distance

`/refresh chunk inrange <chebyshevDistance>`: Refresh all chunks within the given chebyshev distance

`/refresh chunk at <chunkX> <chunkZ>`: Refresh the chunk at given position

All chunk refresh operations only affect chunks within your view distance

Multiple chunk refreshing creates lags on server's network thread due to packet compression, so there is an input thresholder for the command to prevent packet over-accumulation


## removeentity

`/removeentity <target>`: Removed target entities from the world directly and cleanly

Notes that for storage vehicle entities, they won't drop the containing items

This command does not affect players at all

See also: rule [creativeHitRemoveEntity](rules.md#creativehitremoveentity)


## scounter

Similar to carpet's `/counter` command for its hopper counter, this command is used for counting items output from infinity item supplier hoppers created by rule [hopperNoItemCost](rules.md#hoppernoitemcost)

`/scounter`: View statistics for all supplier counters

`/scounter reset`: Reset all supplier counters

`/scounter <color> [realtime]`: View statistics for specified supplier counter. Append suffix ` realtime` to display the rate using real time

`/scounter <color> reset`: Reset specified supplier counter


## sleep

Immediately Block the current thread for given duration, can be used to create lag

Use this command in command block with rule [instantCommandBlock](rules.md#instantcommandblock) to create lag at any time you want

`/sleep`: Show help

`/sleep <duration> (s|ms|us)`: Sleep for given time duration in given time unit

Available time units:

- `s`: Second, 1 * 10 ^ 0s
- `ms`: Milli-second, 1 * 10 ^ -3s
- `us`: Micro-second, 1 * 10 ^ -6s


## xcounter

Similar to carpet's `/counter` command for its hopper counter, this command is used for showing xp statistic xp counters created by rule [hopperXpCounters](rules.md#hopperxpcounters)

`/xcounter`: View statistics for all xp counters

`/xcounter reset`: Reset all xp counters

`/xcounter <color> [realtime]`: View statistics for specified xp counter. Append suffix ` realtime` to display the rate using real time.
Statistics are grouped by the XP amount of XP orbs

`/xcounter <color> reset`: Reset specified xp counter


---

The commands below are extended from fabric-carpet's own commands

## spawn

### mobcapsLocal

**Available in Minecraft 1.18.2+**

`/spawn mobcapsLocal [<player>]`

Display the local mobcap of the specified player in format like carpet's `/spawn mobcaps` command

If no player is specified, it will display the local mobcap of the command source

See also: [tickWarp logger](loggers.md#mobcapslocal)


### natualSpawning

Switch on / off the natural mob spawning with dimension / mob catalogue grained control

- natural spawning enabled: mob will spawn
- natural spawning disabled: mob will not spawn

```
/spawn natualSpawning [at <dimension>] [for <catalogue>] [show] [set <value> [--show]] [resetAll]
```

![spawnNaturalSpawning](images/command/spawnNaturalSpawning.png)

Commands:

- `show`: Show the current natural spawning status. You can click the printed states to toggle it
- `set <value> [--show]`: Set the natural spawning status to the given value. `value` can be `true` or `false`, respectively representing enabling and disabling.
  With `--show`, the new status will be shown after setting
- `resetAll`: Reset all natural spawning status to default state – enabled

Optional condition arguments:

- `at <dimension>`: Specify the dimension to change the natural spawning state. Available options:
  - `current`: The dimension of the command source
  - `minecraft:overworld`: The Overworld
  - `minecraft:the_nether`: The Nether
  - `minecraft:the_end`: The End
- `for <catalogue>`: Specify the mob catalogue change the natural spawning state. Possible options:
  - `monster`: Monster
  - `creature`: Creature
  - `ambient`: Ambient creature (bat)
  - `axolotls`: Axolotls
  - `underground_water_creature`: Underground water creature (glow squid)
  - `water_creature`: Water creature
  - `water_ambient`: Water ambient creature (fish)


## tick

### warp status

`/tick warp status`

Display the current status of tick warping, including starter, estimated remaining time etc.

See [tickWarp logger](loggers.md#tickwarp) for easier access
