package com.saedarm.bigblue;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

/**
 * Headless rules for Big Blue's Revenge. No gdx imports: it never draws or plays
 * sound. Anything the screen should react to is appended to {@link #events}.
 *
 * World units are metres. The house is a grid of 1 m cells; y is up.
 */
public class House {
    public static final float DT = 1f / 60f;
    public static final int PROTOCOL = 5;
    public static final int MAX_PLAYERS = 4;

    // ---------------------------------------------------------------- feel
    public static final float WALK = 4.3f, SPRINT = 6.6f, PLAYER_R = 0.32f, EYE = 1.55f;
    public static final float JUMP_V = 5.4f, GRAVITY = 16f;
    public static final float MAX_HP = 100, CHIA_HP = 200, REGEN_DELAY = 3f, REGEN = 55f;
    public static final float BLEED = 30f, REVIVE_TIME = 3f, IFRAMES = 0.6f;
    public static final int BOARDS = 6;
    public static final float TEAR_TIME = 1.15f, REPAIR_TIME = 0.55f;
    public static final float ENEMY_R = 0.38f, REACH = 1.15f, ATTACK_CD = 1.05f, BASE_HIT = 45f;
    public static final float BREAK_TIME = 9f, INTRO_TIME = 72f;
    public static final int BOX_COST = 950, OVEN_COST = 5000, LEGO_COST = 400, MOUSE_COST = 750, MAX_TRAPS = 8;
    public static final float POWERUP_CHANCE = 0.03f, POWERUP_LIFE = 25f, POWERUP_TIME = 25f;

    // ---------------------------------------------------------------- characters
    public static final int SAM = 0, JACK = 1, JUICE = 2, MOLLY = 3;
    public static final String[] CHAR_NAMES = {"Sam", "Jack", "Juice", "Molly"};
    public static final String[] POWER_NAMES = {"Robot Buddy", "Yuri Unleashed", "P.A. On Duty", "Fresh Loaf"};
    public static final String[] POWER_DESC = {
            "Drops an AI turret that shoots for 15 s",
            "Yuri the Russian blue claws the 6 nearest enemies",
            "Heals and revives everyone within 12 m",
            "Throws Molly's bread. Enemies chase it, then it explodes"};
    public static final float[] POWER_CD = {45, 35, 40, 40};

    // ---------------------------------------------------------------- weapons
    public static final int HITSCAN = 0, CONE = 1, PROJ = 2, CHAIN = 3;
    public static final String[] W_NAME = {"Slingshot", "Nerf Blaster", "Super Soaker", "Paintball Marker",
            "Leaf Blower", "Potato Cannon", "Turkey Launcher", "Bug Zapper Ray", "Glitter Cannon"};
    public static final int[] W_KIND = {HITSCAN, HITSCAN, HITSCAN, HITSCAN, CONE, PROJ, PROJ, CHAIN, CONE};
    public static final int[] W_COST = {300, 1000, 1500, 1250, 1250, 2500, 0, 0, 0};
    public static final float[] W_DMG = {40, 28, 22, 85, 7, 180, 450, 170, 90};
    public static final float[] W_RPM = {200, 620, 80, 300, 600, 70, 60, 260, 140};
    public static final int[] W_MAG = {8, 30, 6, 20, 100, 1, 4, 24, 10};
    public static final int[] W_RES = {72, 180, 48, 120, 300, 30, 24, 144, 80};
    public static final int[] W_PELLETS = {1, 1, 8, 1, 1, 1, 1, 1, 1};
    public static final float[] W_SPREAD = {0.01f, 0.03f, 0.09f, 0.004f, 0, 0, 0, 0.01f, 0};
    public static final float[] W_RELOAD = {1.4f, 2.0f, 2.6f, 2.2f, 3.0f, 1.6f, 3.0f, 2.4f, 2.5f};
    public static final float[] W_RANGE = {60, 60, 14, 80, 6, 0, 0, 40, 9};
    public static final int[] W_PIERCE = {1, 1, 1, 3, 0, 0, 0, 1, 0};
    public static final float[] W_SPLASH = {0, 0, 0, 0, 0, 3.2f, 4.5f, 0, 0};
    public static final float[] W_CONE = {0, 0, 0, 0, 0.5f, 0, 0, 0, 0.35f};
    public static final int[] BOX_POOL = {1, 1, 2, 2, 3, 3, 4, 5, 5, 6, 6, 7, 7, 8, 8};

    // ---------------------------------------------------------------- perks
    public static final int PK_CHIA = 0, PK_OATS = 1, PK_TEA = 2, PK_BREW = 3, PK_POCKET = 4;
    public static final String[] PERK_NAMES = {"Chia Pudding", "Overnight Oats", "Herb Tea", "Cold Brew", "Third Pocket"};
    public static final String[] PERK_DESC = {"Double health", "Reload twice as fast", "Fast revives, self-revive solo",
            "Shoot 33% faster", "Carry a third weapon"};
    public static final int[] PERK_COST = {2500, 2000, 1500, 2000, 4000};

    // ---------------------------------------------------------------- enemies
    public static final int E_GOON = 0, E_SUGAR = 1, E_GRABBER = 2, E_BRUTE = 3, E_GARY = 4, E_BIGBLUE = 5;
    public static final String[] E_NAME = {"Cousin", "Sugar Rush", "Sticky Fingers", "Blueberry Brute", "GARY", "BIG BLUE"};
    public static final float[] E_HPM = {1, 0.55f, 0.8f, 4f, 5f, 8f};
    public static final float[] E_HEIGHT = {1.8f, 1.35f, 1.7f, 2.4f, 1.95f, 2.4f};
    public static final float[] E_RADIUS = {0.38f, 0.32f, 0.36f, 0.55f, 0.5f, 0.72f};
    public static final float[] E_HIT = {1, 0.7f, 0.8f, 1.6f, 1.1f, 2.0f};
    public static final int[] E_STEAL = {0, 0, 10, 0, 25, 0};

    // ---------------------------------------------------------------- powerups
    public static final int PU_AMMO = 0, PU_INSTA = 1, PU_DOUBLE = 2, PU_NUKE = 3, PU_CARPENTER = 4;
    public static final String[] PU_NAMES = {"COSTCO RUN", "GRANDMA'S SLIPPER", "BLACK FRIDAY", "AIR FRYER", "HOME DEPOT HAUL"};
    public static final String[] PU_DESC = {"Max ammo", "Insta-kill", "Double points", "Everything dies", "All windows boarded"};

    // ---------------------------------------------------------------- difficulty / mutators
    public static final String[] DIFF_NAMES = {"Easy", "Normal", "Hard", "Nightmare"};
    static final float[] DIFF_HP = {0.7f, 1f, 1.3f, 1.6f}, DIFF_DMG = {0.6f, 1f, 1.4f, 2f};
    public static final int MU_SPRINT = 0, MU_GLASS = 1, MU_MOON = 2, MU_STINGY = 3, MU_FRIDAY = 4;
    public static final String[] MUT_NAMES = {"Sprint Week", "Glass House", "Moon Bounce", "Stingy", "Black Friday"};
    public static final String[] MUT_DESC = {"Everyone runs from round 1", "Windows break twice as fast",
            "Low gravity", "Half points", "Double points all game"};

    // ---------------------------------------------------------------- phases / states
    public static final int LOBBY = 0, INTRO = 1, PLAYING = 2, OVER = 3;
    public static final int ALIVE = 0, DOWNED = 1, DEAD = 2;
    public static final int ES_OUTSIDE = 0, ES_WINDOW = 1, ES_CLIMB = 2, ES_INSIDE = 3;

    // ---------------------------------------------------------------- events
    public static final int EV_SHOT = 1, EV_HIT = 2, EV_KILL = 3, EV_HEADSHOT = 4, EV_HURT = 5, EV_DOWNED = 6,
            EV_REVIVED = 7, EV_BOARD_BREAK = 8, EV_BOARD_FIX = 9, EV_DOOR = 10, EV_BUY = 11, EV_NO_MONEY = 12,
            EV_BOX_OPEN = 13, EV_BOX_RESULT = 14, EV_BOX_MOVE = 15, EV_PERK = 16, EV_OVEN = 17, EV_RELOAD = 18,
            EV_EMPTY = 19, EV_EXPLODE = 20, EV_PU_SPAWN = 21, EV_PU_GRAB = 22, EV_ROUND_START = 23, EV_ROUND_END = 24,
            EV_LOOT_STOLEN = 25, EV_LOOT_ESCAPED = 26, EV_LOOT_RETURNED = 27, EV_BOSS = 28, EV_POWER = 29,
            EV_CLAW = 30, EV_TURRET = 31, EV_TRAP_PLACE = 32, EV_TRAP_SNAP = 33, EV_MELEE = 34, EV_GAME_OVER = 35,
            EV_GROAN = 36, EV_JUMP = 37, EV_ZAP = 38, EV_BLOW = 39, EV_GLITTER = 40, EV_CHARGE = 41, EV_BOX_TAKE = 42,
            EV_DEAD = 43, EV_WALL_HIT = 44;

    public static class Event {
        public int type, a;
        public float x, y, z;
    }

    // ---------------------------------------------------------------- input
    public static final int P_JUMP = 1, P_RELOAD = 2, P_SWAP = 4, P_MELEE = 8, P_POWER = 16, P_TRAP1 = 32,
            P_TRAP2 = 64, P_USE = 128, P_SKIP = 256, P_SLOT1 = 512, P_SLOT2 = 1024, P_SLOT3 = 2048;

    public static class Input {
        public float yaw, pitch, moveX, moveZ;
        public boolean fire, use, sprint;
        public int presses;

        public void write(DataOutputStream o) throws IOException {
            o.writeFloat(yaw); o.writeFloat(pitch); o.writeFloat(moveX); o.writeFloat(moveZ);
            o.writeByte((fire ? 1 : 0) | (use ? 2 : 0) | (sprint ? 4 : 0));
            o.writeShort(presses);
        }

        public void read(DataInputStream in) throws IOException {
            yaw = in.readFloat(); pitch = in.readFloat(); moveX = in.readFloat(); moveZ = in.readFloat();
            int b = in.readByte();
            fire = (b & 1) != 0; use = (b & 2) != 0; sprint = (b & 4) != 0;
            presses |= in.readShort() & 0xffff;
        }

        public void copyFrom(Input s) {
            yaw = s.yaw; pitch = s.pitch; moveX = s.moveX; moveZ = s.moveZ;
            fire = s.fire; use = s.use; sprint = s.sprint; presses |= s.presses;
        }
    }

    // ---------------------------------------------------------------- entities
    public static class Player {
        public int id, chr, state, points = 500, kills, downs, headshots, revives, cur, perks, selfRevives;
        public String name = "Player";
        public boolean bot, connected = true, onGround = true;
        public float x, y, z, vy, yaw, pitch, hp = MAX_HP, maxHp = MAX_HP, bleed, reviveProg;
        public int[] weapons = {0, -1, -1};
        public boolean[] upg = new boolean[3];
        public int[] mag = {W_MAG[0], 0, 0}, res = {W_RES[0], 0, 0};
        public float fireCd, reloadT, meleeCd, powerCd, lastHurt = -99, repairT, regenBuff, selfReviveT;
        public int boardPtsRound;
        public final Input in = new Input();
        public int prevPresses;

        public int weapon() { return weapons[cur]; }
        public boolean has(int perk) { return (perks & (1 << perk)) != 0; }
        public int slots() { return has(PK_POCKET) ? 3 : 2; }
    }

    public static class Enemy {
        public int id, type, state, window, carrying = -1;
        public float x, y, z, hp, maxHp, timer, speed, stun, attackCd, chargeCd, chargeT, cdx, cdz, slow, hurtT;
        public float sx, sz, lifeT; // climb start, seconds inside without landing a hit
    }

    public static class Window {
        public int cx, cz, ox, oz, room, boards = BOARDS;
        public float tearT;
        public float inX, inZ, outX, outZ;
    }

    public static class Door {
        public int id, cost, room;
        public boolean open;
        public final ArrayList<int[]> cells = new ArrayList<>();
        public float x, z;
    }

    public static final int FX_WALL = 0, FX_PERK = 1, FX_BOX = 2, FX_OVEN = 3;

    public static class Fixture {
        public int type, param, cost, room;
        public float x, z;
        Fixture(int type, int param, int cost, float x, float z) {
            this.type = type; this.param = param; this.cost = cost; this.x = x; this.z = z;
        }
    }

    public static final String[] STASH_NAMES = {"Candy", "Herbs", "Molly's Bread"};

    public static class Stash {
        public String name;
        public float x, z, amount = 100;
        public int room;
    }

    public static class Trap { public int type; public float x, z, t; }
    public static class Pickup { public int type; public float x, z, t; }
    public static class Proj {
        public int kind, owner; // 0 potato, 1 turkey, 2 loaf
        public float x, y, z, vx, vy, vz, dmg, splash, t;
        public boolean landed;
    }
    public static class Turret { public int owner; public float x, z, t, cd, aimX, aimZ; }
    public static class Yuri { public int owner, hits; public float x, z, t; public int target = -1; }

    // ---------------------------------------------------------------- map
    public static final int W = 37, H = 25;
    public static final int C_FLOOR = 0, C_WALL = 1, C_WINDOW = 2, C_DOOR = 3, C_OUT = 4, C_PROP = 5;
    public final int[] cell = new int[W * H];
    public final int[] roomOf = new int[W * H];
    public static final String[] ROOM_NAMES = {"Living Room", "Kitchen", "Upstairs Hall", "Juice's Bedroom", "Garage", "Molly's Bakery"};
    public final boolean[] roomOpen = new boolean[6];
    public final ArrayList<Window> windows = new ArrayList<>();
    public final ArrayList<Door> doors = new ArrayList<>();
    public final ArrayList<Fixture> fixtures = new ArrayList<>();
    public final ArrayList<Fixture> boxSpots = new ArrayList<>();
    public final Stash[] stashes = new Stash[3];

    // ---------------------------------------------------------------- state
    public int phase = LOBBY, round, difficulty = 1, mutators, toSpawn, spawnedRound, totalKills, overReason = -1;
    public float breakT, introT, spawnT, instaT, doubleT, time, groanT;
    public final ArrayList<Player> players = new ArrayList<>();
    public final ArrayList<Enemy> enemies = new ArrayList<>();
    public final ArrayList<Trap> traps = new ArrayList<>();
    public final ArrayList<Pickup> pickups = new ArrayList<>();
    public final ArrayList<Proj> projs = new ArrayList<>();
    public final ArrayList<Turret> turrets = new ArrayList<>();
    public final ArrayList<Yuri> yuris = new ArrayList<>();
    public final ArrayList<Event> events = new ArrayList<>();
    public int boxSpot, boxState, boxWeapon, boxFor = -1, boxUses, boxMoveAt;
    public float boxT;
    public boolean boxUpg;
    int nextEnemyId = 1, powerupsThisRound;
    final ArrayList<Integer> spawnQueue = new ArrayList<>();
    public final Random rng;

    // flow fields (host only)
    final int[] fPlayers = new int[W * H], fExit = new int[W * H], fLure = new int[W * H];
    final int[][] fStash = new int[3][W * H];
    float fieldT;
    final int[] queue = new int[W * H];

    public House(long seed) {
        rng = new Random(seed);
        buildMap();
    }

    // ================================================================ map building
    void buildMap() {
        for (int i = 0; i < W * H; i++) { cell[i] = C_WALL; roomOf[i] = -1; }
        int[][] rooms = { // x0,z0,x1,z1 inclusive interior
                {13, 13, 23, 23}, {1, 13, 11, 23}, {13, 1, 23, 11}, {1, 1, 11, 11}, {25, 13, 35, 23}, {25, 1, 35, 11}};
        for (int r = 0; r < rooms.length; r++)
            for (int x = rooms[r][0]; x <= rooms[r][2]; x++)
                for (int z = rooms[r][1]; z <= rooms[r][3]; z++) { cell[x + z * W] = C_FLOOR; roomOf[x + z * W] = r; }
        // doors: id, cost, room, cells
        addDoor(1, 750, 1, new int[][]{{12, 17}, {12, 18}});
        addDoor(2, 1000, 2, new int[][]{{17, 12}, {18, 12}});
        addDoor(3, 1000, 4, new int[][]{{24, 17}, {24, 18}});
        addDoor(4, 1250, 3, new int[][]{{12, 5}, {12, 6}});
        addDoor(5, 1500, 5, new int[][]{{24, 5}, {24, 6}});
        // windows (wall cell, outward normal)
        addWindow(15, 24, 0, 1); addWindow(21, 24, 0, 1);
        addWindow(0, 17, -1, 0); addWindow(6, 24, 0, 1);
        addWindow(36, 17, 1, 0); addWindow(30, 24, 0, 1);
        addWindow(15, 0, 0, -1); addWindow(21, 0, 0, -1);
        addWindow(0, 6, -1, 0); addWindow(6, 0, 0, -1);
        addWindow(36, 6, 1, 0); addWindow(30, 0, 0, -1);
        // fixtures
        fx(FX_WALL, 1, 13.5f, 15.5f); fx(FX_WALL, 0, 23.5f, 21.5f); fx(FX_PERK, PK_CHIA, 22.5f, 13.5f);
        fx(FX_WALL, 2, 1.5f, 20.5f); fx(FX_PERK, PK_TEA, 10.5f, 22.5f);
        fx(FX_WALL, 4, 35.5f, 20.5f); fx(FX_WALL, 5, 29.5f, 13.5f); fx(FX_PERK, PK_BREW, 25.5f, 22.5f);
        fx(FX_WALL, 3, 13.5f, 3.5f); fx(FX_PERK, PK_OATS, 22.5f, 1.5f);
        fx(FX_PERK, PK_POCKET, 1.5f, 1.5f);
        fx(FX_OVEN, 0, 26.8f, 2.6f);
        box(14.5f, 22.5f); box(33.5f, 14.5f); box(18.5f, 1.5f); box(6.5f, 9.5f);
        stash(0, 18.0f, 21.7f); stash(1, 5.5f, 15.5f); stash(2, 34.5f, 9.5f);
        buildProps();
        roomOpen[0] = true;
    }

    // ================================================================ furniture
    /** A piece of furniture: a Poly Haven model in assets/props/<model>/, placed in world metres. Solid cells block walking, not shots. */
    public static class Prop {
        public String model;
        public float x, y, z, rot, scale;
        Prop(String model, float x, float y, float z, float rot, float scale) {
            this.model = model; this.x = x; this.y = y; this.z = z; this.rot = rot; this.scale = scale;
        }
    }

    public final ArrayList<Prop> props = new ArrayList<>();

    /** rot: degrees around Y. 0 = the model's front faces +z (south), 180 = north, 90 = east, -90 = west. */
    void prop(String model, float x, float y, float z, float rot, float scale, int... solidCells) {
        props.add(new Prop(model, x, y, z, rot, scale));
        for (int i = 0; i + 1 < solidCells.length; i += 2) {
            int c = solidCells[i] + solidCells[i + 1] * W;
            if (cell[c] == C_FLOOR) cell[c] = C_PROP;
        }
    }

    void buildProps() {
        // Living Room
        prop("Sofa_01", 18.0f, 0, 23.62f, 180, 1.15f, 17, 23, 18, 23);
        prop("CoffeeTable_01", 18.0f, 0, 21.7f, 0, 1);
        prop("ClassicConsole_01", 20.9f, 0, 13.36f, 0, 1, 20, 13, 21, 13);
        prop("Television_01", 20.9f, 0.95f, 13.4f, 0, 1.3f);
        prop("ArmChair_01", 13.47f, 0, 20.5f, 90, 1.1f, 13, 20);
        prop("wall_clock", 16.0f, 2.2f, 13.01f, 0, 1.2f);
        prop("fancy_picture_frame_01", 23.98f, 1.7f, 19.0f, -90, 1.5f);
        prop("ceiling_fan", 18.5f, 3.0f, 18.5f, 0, 1);
        // Kitchen
        prop("electric_stove", 2.5f, 0, 13.32f, 0, 1.1f, 2, 13);
        prop("painted_wooden_cabinet", 3.6f, 0, 13.3f, 0, 1, 3, 13);
        prop("painted_wooden_cabinet", 4.8f, 0, 13.3f, 0, 1, 4, 13);
        prop("vintage_microwave", 4.2f, 1.18f, 13.4f, 0, 0.55f);
        prop("dining_table", 7.5f, 0, 19.5f, 0, 1, 6, 19, 7, 19, 8, 19);
        prop("dining_chair_02", 6.9f, 0, 18.25f, 0, 1);
        prop("dining_chair_02", 8.1f, 0, 20.75f, 180, 1);
        prop("WoodenTable_03", 5.5f, 0, 15.5f, 0, 1);
        // Upstairs Hall
        prop("wooden_bookshelf_worn", 13.32f, 0, 8.75f, 90, 1, 13, 8, 13, 9);
        prop("vintage_grandfather_clock_01", 23.78f, 0, 9.5f, -90, 1, 23, 9);
        prop("painted_wooden_bench", 20.5f, 0, 11.72f, 180, 1, 20, 11);
        prop("hanging_picture_frame_02", 16.0f, 1.8f, 1.01f, 0, 1.4f);
        // Juice's Bedroom
        prop("GothicBed_01", 2.07f, 0, 9.0f, 90, 1, 1, 8, 2, 8, 1, 9, 2, 9);
        prop("painted_wooden_nightstand", 1.28f, 0, 10.55f, 90, 1, 1, 10);
        prop("alarm_clock_01", 1.28f, 0.62f, 10.55f, 90, 1.5f);
        prop("vintage_wooden_drawer_01", 9.5f, 0, 1.46f, 0, 1, 8, 1, 9, 1, 10, 1);
        // Garage
        prop("covered_car", 30.5f, 0, 19.0f, 0, 1, 29, 17, 30, 17, 31, 17, 29, 18, 30, 18, 31, 18, 29, 19, 30, 19, 31, 19, 29, 20, 30, 20, 31, 20);
        prop("steel_frame_shelves_01", 26.5f, 0, 13.27f, 0, 0.1f, 26, 13);
        prop("metal_tool_chest", 33.5f, 0, 23.78f, 180, 1.2f, 33, 23);
        prop("old_tyre", 35.55f, 0.3f, 23.4f, -90, 1);
        prop("cardboard_box_01", 32.3f, 0, 13.3f, 0, 1.3f, 32, 13);
        prop("propane_tank", 35.6f, 0, 13.4f, 0, 1.2f, 35, 13);
        prop("garden_gnome", 27.5f, 0, 23.7f, 180, 1);
        // Molly's Bakery
        prop("scandinavian_masonry_heater", 26.8f, 0, 1.55f, 0, 0.9f, 26, 1, 27, 1, 26, 2, 27, 2);
        prop("WoodenTable_03", 30.5f, 0, 7.5f, 0, 1, 30, 7);
        prop("carrot_cake", 30.1f, 0.83f, 7.5f, 0, 1.5f);
        prop("croissant", 30.9f, 0.83f, 7.4f, 30, 1.5f);
        prop("painted_wooden_shelves", 32.5f, 0, 12.0f, 180, 1.2f, 32, 11);
        prop("WoodenTable_01", 34.5f, 0, 9.5f, 90, 1);
        // Yard
        prop("wooden_picnic_table", -7f, 0, 30f, 20, 1);
        prop("metal_trash_can", 41f, 0, -4f, 90, 1);
        prop("garden_gnome", 1.5f, 0, -2.5f, 180, 1.4f);
        // perk fridges and the oven block walking too
        for (Fixture f : fixtures)
            if (f.type == FX_PERK) { int c = (int) f.x + (int) f.z * W; if (cell[c] == C_FLOOR) cell[c] = C_PROP; }
    }

    void addDoor(int id, int cost, int room, int[][] cs) {
        Door d = new Door();
        d.id = id; d.cost = cost; d.room = room;
        for (int[] c : cs) { d.cells.add(c); cell[c[0] + c[1] * W] = C_DOOR; d.x += c[0] + 0.5f; d.z += c[1] + 0.5f; }
        d.x /= cs.length; d.z /= cs.length;
        doors.add(d);
    }

    void addWindow(int cx, int cz, int ox, int oz) {
        Window w = new Window();
        w.cx = cx; w.cz = cz; w.ox = ox; w.oz = oz;
        cell[cx + cz * W] = C_WINDOW;
        w.room = roomOf[(cx - ox) + (cz - oz) * W];
        w.inX = cx + 0.5f - ox * 1.0f; w.inZ = cz + 0.5f - oz * 1.0f;
        w.outX = cx + 0.5f + ox * 0.95f; w.outZ = cz + 0.5f + oz * 0.95f;
        windows.add(w);
    }

    void fx(int type, int param, float x, float z) {
        int cost = type == FX_WALL ? W_COST[param] : type == FX_PERK ? PERK_COST[param] : type == FX_OVEN ? OVEN_COST : BOX_COST;
        Fixture f = new Fixture(type, param, cost, x, z);
        f.room = roomOf[(int) x + (int) z * W];
        fixtures.add(f);
    }

    void box(float x, float z) {
        Fixture f = new Fixture(FX_BOX, boxSpots.size(), BOX_COST, x, z);
        f.room = roomOf[(int) x + (int) z * W];
        boxSpots.add(f);
    }

    void stash(int i, float x, float z) {
        Stash s = new Stash();
        s.name = STASH_NAMES[i]; s.x = x; s.z = z; s.room = roomOf[(int) x + (int) z * W];
        stashes[i] = s;
    }

    public int cellAt(float x, float z) {
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        if (cx < 0 || cz < 0 || cx >= W || cz >= H) return C_OUT;
        return cell[cx + cz * W];
    }

    public boolean solid(int cx, int cz) {
        if (cx < 0 || cz < 0 || cx >= W || cz >= H) return false; // outside the house is open yard
        int c = cell[cx + cz * W];
        return c == C_WALL || c == C_WINDOW || c == C_DOOR || c == C_PROP;
    }

    /** Inside-house walkable cell for pathing. */
    boolean walk(int cx, int cz) {
        if (cx < 0 || cz < 0 || cx >= W || cz >= H) return false;
        int i = cx + cz * W;
        if (cell[i] != C_FLOOR) return false;
        int r = roomOf[i];
        return r < 0 || roomOpen[r];
    }

    public int roomAt(float x, float z) {
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        if (cx < 0 || cz < 0 || cx >= W || cz >= H) return -1;
        return roomOf[cx + cz * W];
    }

    // ================================================================ lobby
    public Player addPlayer(String name, int chr, boolean bot) {
        if (players.size() >= MAX_PLAYERS) return null;
        Player p = new Player();
        int id = 0;
        while (find(id) != null) id++;
        p.id = id; p.name = name; p.chr = chr; p.bot = bot;
        players.add(p);
        return p;
    }

    public Player find(int id) {
        for (Player p : players) if (p.id == id) return p;
        return null;
    }

    public void start() {
        if (phase != LOBBY) return;
        float[][] spots = {{17.5f, 17.5f}, {19.5f, 17.5f}, {17.5f, 19.5f}, {19.5f, 19.5f}};
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            p.x = spots[i][0]; p.z = spots[i][1]; p.y = 0; p.yaw = (float) Math.PI;
            p.points = 500; p.state = ALIVE;
            resetLoadout(p);
            p.powerCd = 8;
        }
        boxSpot = 0; boxMoveAt = 6 + rng.nextInt(6);
        buildStaticFields();
        buildPlayerField();
        phase = INTRO; introT = INTRO_TIME;
    }

    void resetLoadout(Player p) {
        p.weapons[0] = 0; p.weapons[1] = -1; p.weapons[2] = -1;
        p.upg[0] = p.upg[1] = p.upg[2] = false;
        p.mag[0] = W_MAG[0]; p.res[0] = W_RES[0]; p.cur = 0;
        p.perks = 0; p.maxHp = MAX_HP; p.hp = MAX_HP; p.reloadT = 0;
    }

    // ================================================================ main tick
    public void step() {
        time += DT;
        if (phase == LOBBY || phase == OVER) { for (Player p : players) p.in.presses = 0; return; }
        if (phase == INTRO) {
            introT -= DT;
            boolean allSkip = true;
            for (Player p : players) {
                if (!p.bot && (p.in.presses & P_SKIP) != 0) p.reviveProg = 1; // reuse as skip flag
                if (!p.bot && p.reviveProg < 1) allSkip = false;
                p.in.presses = 0;
            }
            if (introT <= 0 || allSkip) {
                for (Player p : players) p.reviveProg = 0;
                phase = PLAYING;
                startRound(1);
            }
            return;
        }
        // PLAYING
        if (instaT > 0) instaT -= DT;
        if (doubleT > 0) doubleT -= DT;
        fieldT -= DT;
        if (fieldT <= 0) { fieldT = 0.2f; buildPlayerField(); }
        for (Player p : players) updatePlayer(p);
        updateEnemies();
        updateSpawning();
        updateProjs();
        updateTraps();
        updatePowers();
        updatePickups();
        updateBox();
        if (breakT > 0) {
            breakT -= DT;
            if (breakT <= 0) startRound(round + 1);
        } else if (toSpawn <= 0 && enemies.isEmpty()) {
            endRound();
        }
        checkOver();
        groanT -= DT;
        if (groanT <= 0 && !enemies.isEmpty()) {
            groanT = 1.5f + rng.nextFloat() * 2.5f;
            Enemy e = enemies.get(rng.nextInt(enemies.size()));
            ev(EV_GROAN, e.type, e.x, 1.5f, e.z);
        }
    }

    // ================================================================ rounds
    public static float baseHp(int round) {
        return round < 10 ? 150 + 100 * (round - 1) : (float) (1050 * Math.pow(1.1, round - 9));
    }

    int humansAndBots() { return Math.max(1, players.size()); }

    void startRound(int r) {
        round = r;
        breakT = 0;
        powerupsThisRound = 0;
        spawnedRound = 0;
        for (Player p : players) {
            p.boardPtsRound = 0;
            if (p.state == DEAD) {
                p.state = ALIVE;
                resetLoadout(p);
                Player anchor = null;
                for (Player q : players) if (q != p && q.state == ALIVE) { anchor = q; break; }
                p.x = anchor != null ? anchor.x : 18.5f; p.z = anchor != null ? anchor.z : 18.5f; p.y = 0;
                ev(EV_REVIVED, p.id, p.x, 1, p.z);
            }
        }
        int n = (int) ((6 + 2.5f * r + 0.12f * r * r) * (1 + 0.5f * (humansAndBots() - 1)));
        spawnQueue.clear();
        if (r % 5 == 0) spawnQueue.add(E_BIGBLUE);
        if (r % 5 == 3 || r % 10 == 0) spawnQueue.add(E_GARY); // every 10th round: the happy couple
        for (int i = 0; i < n; i++) {
            float roll = rng.nextFloat();
            int t = E_GOON;
            if (r >= 5 && roll < 0.08f) t = E_BRUTE;
            else if (r >= 2 && roll < 0.18f) t = E_GRABBER;
            else if (r >= 3 && roll < 0.33f) t = E_SUGAR;
            spawnQueue.add(t);
        }
        // shuffle but keep bosses near the front
        for (int i = spawnQueue.size() - 1; i > 2; i--) {
            int j = 2 + rng.nextInt(i - 1);
            Integer a = spawnQueue.get(i); spawnQueue.set(i, spawnQueue.get(j)); spawnQueue.set(j, a);
        }
        toSpawn = spawnQueue.size();
        spawnT = r == 1 ? 2f : 3f;
        ev(EV_ROUND_START, r, 0, 0, 0);
    }

    void endRound() {
        breakT = BREAK_TIME;
        for (Stash s : stashes) s.amount = Math.min(100, s.amount + 10);
        ev(EV_ROUND_END, round, 0, 0, 0);
    }

    void checkOver() {
        if (phase != PLAYING) return;
        for (int i = 0; i < 3; i++) if (stashes[i].amount <= 0) { gameOver(i); return; }
        boolean anyAlive = false;
        for (Player p : players) if (p.state == ALIVE || (p.state == DOWNED && p.selfReviveT > 0)) anyAlive = true;
        if (!anyAlive && !players.isEmpty()) gameOver(3);
    }

    void gameOver(int reason) {
        phase = OVER;
        overReason = reason;
        ev(EV_GAME_OVER, reason, 0, 0, 0);
    }

    public boolean mutator(int m) { return (mutators & (1 << m)) != 0; }

    int pts(int base) {
        float m = 1;
        if (doubleT > 0 || mutator(MU_FRIDAY)) m *= 2;
        if (mutator(MU_STINGY)) m *= 0.5f;
        return Math.round(base * m);
    }

    void ev(int type, int a, float x, float y, float z) {
        Event e = new Event();
        e.type = type; e.a = a; e.x = x; e.y = y; e.z = z;
        events.add(e);
    }

    // ================================================================ players
    void updatePlayer(Player p) {
        Input in = p.in;
        int pr = in.presses;
        in.presses = 0;
        p.yaw = in.yaw;
        p.pitch = Math.max(-1.45f, Math.min(1.45f, in.pitch));
        if (p.fireCd > 0) p.fireCd -= DT;
        if (p.meleeCd > 0) p.meleeCd -= DT;
        if (p.regenBuff > 0) p.regenBuff -= DT;
        if (p.state == DEAD) return;
        if (p.state == DOWNED) {
            p.bleed -= DT;
            if (p.selfReviveT > 0) {
                p.selfReviveT -= DT;
                if (p.selfReviveT <= 0) revive(p);
            }
            if (p.state == DOWNED && p.bleed <= 0) {
                p.state = DEAD;
                ev(EV_DEAD, p.id, p.x, 0.3f, p.z);
            }
            return;
        }
        if (p.powerCd > 0) p.powerCd -= DT;
        // ---- movement
        float s = (float) Math.sin(p.yaw), c = (float) Math.cos(p.yaw);
        float mx = in.moveX, mz = in.moveZ;
        float len = (float) Math.sqrt(mx * mx + mz * mz);
        if (len > 1) { mx /= len; mz /= len; }
        boolean sprint = in.sprint && mz > 0.3f && p.reloadT <= 0;
        float sp = sprint ? SPRINT : WALK;
        float vx = (s * mz - c * mx) * sp, vz = (c * mz + s * mx) * sp;
        moveCircle(p, vx * DT, vz * DT, PLAYER_R, true);
        float grav = mutator(MU_MOON) ? GRAVITY * 0.35f : GRAVITY;
        if ((pr & P_JUMP) != 0 && p.onGround) { p.vy = JUMP_V; p.onGround = false; ev(EV_JUMP, p.id, p.x, 0, p.z); }
        p.vy -= grav * DT;
        p.y += p.vy * DT;
        if (p.y <= 0) { p.y = 0; p.vy = 0; p.onGround = true; }
        // ---- regen
        if (time - p.lastHurt > REGEN_DELAY || p.regenBuff > 0) p.hp = Math.min(p.maxHp, p.hp + REGEN * (p.regenBuff > 0 ? 3 : 1) * DT);
        // ---- weapons
        if ((pr & P_SWAP) != 0) {
            for (int k = 1; k <= 3; k++) {
                int n = (p.cur + k) % p.slots();
                if (p.weapons[n] >= 0) { if (n != p.cur) { p.cur = n; p.reloadT = 0; p.fireCd = 0.35f; } break; }
            }
        }
        int[] slotBits = {P_SLOT1, P_SLOT2, P_SLOT3};
        for (int k = 0; k < 3; k++)
            if ((pr & slotBits[k]) != 0 && k < p.slots() && p.weapons[k] >= 0 && k != p.cur) { p.cur = k; p.reloadT = 0; p.fireCd = 0.35f; }
        int w = p.weapon();
        if (p.reloadT > 0) {
            p.reloadT -= DT;
            if (p.reloadT <= 0) {
                int need = magOf(w, p.upg[p.cur]) - p.mag[p.cur];
                int take = Math.min(need, p.res[p.cur]);
                p.mag[p.cur] += take; p.res[p.cur] -= take;
            }
        }
        boolean wantReload = (pr & P_RELOAD) != 0 || (in.fire && p.mag[p.cur] == 0);
        if (wantReload && p.reloadT <= 0 && p.mag[p.cur] < magOf(w, p.upg[p.cur]) && p.res[p.cur] > 0) {
            p.reloadT = W_RELOAD[w] * (p.has(PK_OATS) ? 0.5f : 1f);
            ev(EV_RELOAD, p.id * 16 + w, p.x, 1, p.z);
        }
        if (in.fire && p.fireCd <= 0 && p.reloadT <= 0) {
            if (p.mag[p.cur] > 0) fire(p);
            else if (p.res[p.cur] == 0) { p.fireCd = 0.4f; ev(EV_EMPTY, p.id, p.x, 1, p.z); }
        }
        if ((pr & P_MELEE) != 0 && p.meleeCd <= 0) melee(p);
        // ---- power
        if ((pr & P_POWER) != 0 && p.powerCd <= 0) usePower(p);
        // ---- traps
        if ((pr & P_TRAP1) != 0) placeTrap(p, 0);
        if ((pr & P_TRAP2) != 0) placeTrap(p, 1);
        // ---- use / interact
        Player downed = null;
        for (Player q : players)
            if (q != p && q.state == DOWNED && dist2(p.x, p.z, q.x, q.z) < 1.8f * 1.8f) downed = q;
        if (downed != null && in.use) {
            downed.reviveProg += DT / (REVIVE_TIME * (p.has(PK_TEA) ? 0.5f : 1f));
            if (downed.reviveProg >= 1) { revive(downed); p.revives++; p.points += pts(150); }
        } else {
            for (Player q : players) if (q.state == DOWNED && q.reviveProg > 0 && !nearReviver(q)) q.reviveProg = 0;
            if ((pr & P_USE) != 0) interact(p);
            Window win = nearWindow(p);
            if (in.use && win != null && win.boards < BOARDS) {
                p.repairT -= DT;
                if (p.repairT <= 0) {
                    p.repairT = REPAIR_TIME;
                    win.boards++;
                    if (p.boardPtsRound < 500) { int g = pts(10); p.points += g; p.boardPtsRound += g; }
                    ev(EV_BOARD_FIX, windows.indexOf(win), win.cx + 0.5f, 1.2f, win.cz + 0.5f);
                    // shove an enemy waiting at the window back a bit
                }
            } else p.repairT = 0.15f;
        }
    }

    boolean nearReviver(Player q) {
        for (Player p : players)
            if (p != q && p.state == ALIVE && p.in.use && dist2(p.x, p.z, q.x, q.z) < 1.8f * 1.8f) return true;
        return false;
    }

    void revive(Player p) {
        p.state = ALIVE;
        p.hp = p.maxHp * 0.5f;
        p.reviveProg = 0;
        p.selfReviveT = 0;
        p.lastHurt = time;
        ev(EV_REVIVED, p.id, p.x, 1, p.z);
    }

    public Window nearWindow(Player p) {
        Window best = null;
        float bd = 2.0f * 2.0f;
        for (Window w : windows) {
            if (!roomOpen[w.room]) continue;
            float d = dist2(p.x, p.z, w.inX, w.inZ);
            if (d < bd) { bd = d; best = w; }
        }
        return best;
    }

    /** What the player would interact with if they pressed E (for prompts and the bot). */
    public Object interactTarget(Player p) {
        Object best = null;
        float bd = 2.1f * 2.1f;
        for (Door d : doors) {
            if (d.open) continue;
            float dd = dist2(p.x, p.z, d.x, d.z);
            if (dd < bd) { bd = dd; best = d; }
        }
        for (Fixture f : fixtures) {
            if (!roomOpen[f.room]) continue;
            float dd = dist2(p.x, p.z, f.x, f.z);
            if (dd < bd) { bd = dd; best = f; }
        }
        Fixture b = boxSpots.get(boxSpot);
        if (boxState != 3 && roomOpen[b.room]) {
            float dd = dist2(p.x, p.z, b.x, b.z);
            if (dd < bd) { best = b; }
        }
        return best;
    }

    void interact(Player p) {
        Object t = interactTarget(p);
        if (t == null) return;
        if (t instanceof Door) {
            Door d = (Door) t;
            if (p.points < d.cost) { ev(EV_NO_MONEY, p.id, p.x, 1, p.z); return; }
            p.points -= d.cost;
            openDoor(d);
            return;
        }
        Fixture f = (Fixture) t;
        if (f.type == FX_WALL) {
            int w = f.param;
            int slot = slotOf(p, w);
            if (slot >= 0) { // ammo
                int cost = p.upg[slot] ? 4500 : Math.max(150, f.cost / 2);
                if (p.res[slot] >= resOf(w, p.upg[slot])) return;
                if (p.points < cost) { ev(EV_NO_MONEY, p.id, p.x, 1, p.z); return; }
                p.points -= cost;
                p.res[slot] = resOf(w, p.upg[slot]);
                ev(EV_BUY, p.id * 16 + w, f.x, 1, f.z);
            } else {
                if (p.points < f.cost) { ev(EV_NO_MONEY, p.id, p.x, 1, p.z); return; }
                p.points -= f.cost;
                give(p, w, false);
                ev(EV_BUY, p.id * 16 + w, f.x, 1, f.z);
            }
        } else if (f.type == FX_PERK) {
            if (p.has(f.param)) return;
            if (Integer.bitCount(p.perks) >= 4) return;
            if (p.points < f.cost) { ev(EV_NO_MONEY, p.id, p.x, 1, p.z); return; }
            p.points -= f.cost;
            p.perks |= 1 << f.param;
            if (f.param == PK_CHIA) { p.maxHp = CHIA_HP; p.hp = CHIA_HP; }
            ev(EV_PERK, p.id * 16 + f.param, f.x, 1, f.z);
        } else if (f.type == FX_OVEN) {
            int w = p.weapon();
            if (p.upg[p.cur] || p.reloadT > 0) return;
            if (p.points < f.cost) { ev(EV_NO_MONEY, p.id, p.x, 1, p.z); return; }
            p.points -= f.cost;
            p.upg[p.cur] = true;
            p.mag[p.cur] = magOf(w, true); p.res[p.cur] = resOf(w, true);
            ev(EV_OVEN, p.id * 16 + w, f.x, 1, f.z);
        } else if (f.type == FX_BOX) {
            if (boxState == 0) {
                if (p.points < BOX_COST) { ev(EV_NO_MONEY, p.id, p.x, 1, p.z); return; }
                p.points -= BOX_COST;
                boxState = 1; boxT = 3.2f; boxFor = p.id; boxUses++;
                ev(EV_BOX_OPEN, p.id, f.x, 1, f.z);
            } else if (boxState == 2 && boxFor == p.id) {
                if (boxWeapon >= 0) give(p, boxWeapon, false);
                ev(EV_BOX_TAKE, p.id * 16 + Math.max(0, boxWeapon), f.x, 1, f.z);
                boxState = 0; boxFor = -1;
            }
        }
    }

    int slotOf(Player p, int w) {
        for (int i = 0; i < 3; i++) if (p.weapons[i] == w) return i;
        return -1;
    }

    void give(Player p, int w, boolean upg) {
        int slot = -1;
        for (int i = 0; i < p.slots(); i++) if (p.weapons[i] < 0) { slot = i; break; }
        if (slot < 0) slot = p.cur;
        p.weapons[slot] = w; p.upg[slot] = upg;
        p.mag[slot] = magOf(w, upg); p.res[slot] = resOf(w, upg);
        p.cur = slot; p.reloadT = 0; p.fireCd = 0.4f;
    }

    public static int magOf(int w, boolean u) { return u ? (int) (W_MAG[w] * 1.5f + 0.5f) : W_MAG[w]; }
    public static int resOf(int w, boolean u) { return u ? (int) (W_RES[w] * 1.5f + 0.5f) : W_RES[w]; }

    public void openDoor(Door d) {
        d.open = true;
        for (int[] c : d.cells) cell[c[0] + c[1] * W] = C_FLOOR;
        roomOpen[d.room] = true;
        ev(EV_DOOR, d.id, d.x, 1.2f, d.z);
        buildStaticFields();
    }

    // ================================================================ shooting
    void fire(Player p) {
        int w = p.weapon();
        boolean u = p.upg[p.cur];
        float rate = W_RPM[w] * (p.has(PK_BREW) ? 1.33f : 1f);
        p.fireCd = 60f / rate;
        p.mag[p.cur]--;
        float mult = u ? 2f : 1f;
        float ex = p.x, ey = p.y + EYE, ez = p.z;
        float cp = (float) Math.cos(p.pitch);
        float dx = (float) Math.sin(p.yaw) * cp, dy = (float) Math.sin(p.pitch), dz = (float) Math.cos(p.yaw) * cp;
        int kind = W_KIND[w];
        if (kind == HITSCAN || kind == CHAIN) {
            if (w != 4) ev(EV_SHOT, p.id * 16 + w, ex, ey, ez);
            for (int k = 0; k < W_PELLETS[w]; k++) {
                float sp = W_SPREAD[w] * (p.in.moveX != 0 || p.in.moveZ != 0 ? 1.6f : 1f);
                float ddx = dx + (rng.nextFloat() - 0.5f) * 2 * sp, ddy = dy + (rng.nextFloat() - 0.5f) * 2 * sp,
                        ddz = dz + (rng.nextFloat() - 0.5f) * 2 * sp;
                float l = (float) Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz);
                ddx /= l; ddy /= l; ddz /= l;
                hitscan(p, w, ex, ey, ez, ddx, ddy, ddz, W_DMG[w] * mult, kind == CHAIN);
            }
        } else if (kind == CONE) {
            ev(w == 4 ? EV_BLOW : EV_GLITTER, p.id * 16 + w, ex, ey, ez);
            float range = W_RANGE[w], cosA = (float) Math.cos(W_CONE[w]);
            for (int i = enemies.size() - 1; i >= 0; i--) {
                Enemy e = enemies.get(i);
                float tx = e.x - ex, ty = (e.y + E_HEIGHT[e.type] * 0.5f) - ey, tz = e.z - ez;
                float d = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
                if (d > range || d < 0.01f) continue;
                if ((tx * dx + ty * dy + tz * dz) / d < cosA) continue;
                if (!los(ex, ez, e.x, e.z)) continue;
                if (w == 4) { // leaf blower: push
                    if (e.state == ES_INSIDE) {
                        float push = (e.type == E_BIGBLUE ? 1.2f : e.type == E_BRUTE ? 3f : 7f) * DT * 6;
                        moveEnemy(e, tx / d * push, tz / d * push);
                    }
                } else e.stun = Math.max(e.stun, 1.5f);
                damage(e, W_DMG[w] * mult, p, false, false);
            }
        } else if (kind == PROJ) {
            ev(EV_SHOT, p.id * 16 + w, ex, ey, ez);
            Proj pj = new Proj();
            pj.kind = w == 5 ? 0 : 1; pj.owner = p.id;
            float speed = w == 5 ? 28 : 22;
            pj.x = ex + dx * 0.6f; pj.y = ey - 0.15f; pj.z = ez + dz * 0.6f;
            pj.vx = dx * speed; pj.vy = dy * speed + 1.5f; pj.vz = dz * speed;
            pj.dmg = W_DMG[w] * mult; pj.splash = W_SPLASH[w] * (u ? 1.25f : 1f);
            projs.add(pj);
        }
    }

    final ArrayList<Enemy> tmpHit = new ArrayList<>();

    void hitscan(Player p, int w, float ex, float ey, float ez, float dx, float dy, float dz, float dmg, boolean chain) {
        float wall = wallDist(ex, ez, dx, dz, W_RANGE[w]);
        float hdist = Math.abs(dy) > 1e-4 ? (dy > 0 ? (3.0f - ey) / dy : -ey / dy) : 999; // ceiling/floor
        boolean inside = cellAt(ex, ez) != C_OUT;
        float maxD = Math.min(wall, inside ? hdist : (dy < 0 ? -ey / dy : 999));
        tmpHit.clear();
        // collect hits sorted by distance (simple insertion)
        ArrayList<float[]> hits = new ArrayList<>();
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            float r = E_RADIUS[e.type];
            float t = rayCyl(ex, ez, dx, dz, e.x, e.z, r);
            if (t < 0 || t > maxD) continue;
            float hy = ey + dy * t;
            float h = E_HEIGHT[e.type];
            if (hy < e.y || hy > e.y + h) continue;
            hits.add(new float[]{t, i, hy >= e.y + h * 0.78f ? 1 : 0});
        }
        hits.sort((a, b) -> Float.compare(a[0], b[0]));
        int pierce = W_PIERCE[w];
        float endD = maxD;
        int n = 0;
        for (float[] h : hits) {
            if (n >= pierce) { endD = h[0]; break; }
            Enemy e = enemies.get((int) h[1]);
            tmpHit.add(e);
            n++;
            endD = h[0];
        }
        for (int i = 0; i < tmpHit.size(); i++) {
            Enemy e = tmpHit.get(i);
            boolean head = hits.get(i)[2] > 0;
            ev(EV_HIT, head ? 1 : 0, e.x, e.y + E_HEIGHT[e.type] * (head ? 0.88f : 0.55f), e.z);
            damage(e, dmg * (head ? 2f : 1f), p, head, false);
        }
        if (tmpHit.isEmpty()) ev(EV_WALL_HIT, w, ex + dx * endD, ey + dy * endD, ez + dz * endD);
        if (chain && !tmpHit.isEmpty()) {
            Enemy from = tmpHit.get(0);
            float fx = from.x, fz = from.z;
            ArrayList<Enemy> done = new ArrayList<>(tmpHit);
            for (int k = 0; k < 4; k++) {
                Enemy best = null;
                float bd = 4.5f * 4.5f;
                for (Enemy e : enemies) {
                    if (done.contains(e) || e.hp <= 0) continue;
                    float d = dist2(fx, fz, e.x, e.z);
                    if (d < bd) { bd = d; best = e; }
                }
                if (best == null) break;
                ev(EV_ZAP, 0, best.x, 1.2f, best.z);
                done.add(best);
                fx = best.x; fz = best.z;
                damage(best, dmg * 0.75f, p, false, false);
            }
        }
    }

    static float rayCyl(float ox, float oz, float dx, float dz, float cx, float cz, float r) {
        // project ray in xz; dx,dz not normalised (they carry the cos(pitch) factor) which keeps t in 3D units
        float fx = ox - cx, fz = oz - cz;
        float a = dx * dx + dz * dz;
        if (a < 1e-8f) return -1;
        float b = 2 * (fx * dx + fz * dz);
        float c = fx * fx + fz * fz - r * r;
        float disc = b * b - 4 * a * c;
        if (disc < 0) return -1;
        float sq = (float) Math.sqrt(disc);
        float t = (-b - sq) / (2 * a);
        if (t < 0) t = (-b + sq) / (2 * a);
        return t;
    }

    /** Distance along a 3D ray (xz components given) until it hits a solid wall cell. */
    public float wallDist(float ox, float oz, float dx, float dz, float max) {
        float step = 0.08f;
        float l = (float) Math.sqrt(dx * dx + dz * dz);
        if (l < 1e-5f) return max;
        float sx = dx / l, sz = dz / l;
        float flat = 0, maxFlat = max * l;
        while (flat < maxFlat) {
            float x = ox + sx * flat, z = oz + sz * flat;
            int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
            if (solid(cx, cz) && cell[cx + cz * W] != C_WINDOW && cell[cx + cz * W] != C_PROP) return flat / l; // shots fit between boards and over furniture
            flat += step;
        }
        return max;
    }

    public Window windowAt(int cx, int cz) {
        for (Window w : windows) if (w.cx == cx && w.cz == cz) return w;
        return null;
    }

    public boolean los(float ax, float az, float bx, float bz) {
        float dx = bx - ax, dz = bz - az;
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d < 0.01f) return true;
        return wallDist(ax, az, dx / d, dz / d, d) >= d - 0.3f;
    }

    void melee(Player p) {
        p.meleeCd = 0.65f;
        float dx = (float) Math.sin(p.yaw), dz = (float) Math.cos(p.yaw);
        ev(EV_MELEE, p.id, p.x, 1, p.z);
        Enemy best = null;
        float bd = 1.7f;
        for (Enemy e : enemies) {
            float tx = e.x - p.x, tz = e.z - p.z;
            float d = (float) Math.sqrt(tx * tx + tz * tz);
            if (d - E_RADIUS[e.type] > bd || d < 0.01f) continue;
            if ((tx * dx + tz * dz) / d < 0.5f) continue;
            bd = d; best = e;
        }
        if (best != null) {
            ev(EV_HIT, 2, best.x, best.y + 1.1f, best.z);
            float dmg = Math.max(150, baseHp(round) * 0.35f);
            damage(best, dmg, p, false, true);
        }
    }

    void damage(Enemy e, float dmg, Player by, boolean head, boolean melee) {
        if (e.hp <= 0) return;
        boolean boss = e.type == E_GARY || e.type == E_BIGBLUE;
        if (instaT > 0 && !boss) dmg = e.hp + 1;
        e.hp -= dmg;
        e.hurtT = 0.12f;
        if (by != null) by.points += pts(10);
        if (e.hp <= 0) kill(e, by, head, melee);
    }

    void kill(Enemy e, Player by, boolean head, boolean melee) {
        e.hp = 0;
        enemies.remove(e);
        totalKills++;
        ev(EV_KILL, e.type, e.x, e.y + E_HEIGHT[e.type] * 0.5f, e.z);
        if (head) ev(EV_HEADSHOT, by != null ? by.id : 0, e.x, e.y + E_HEIGHT[e.type], e.z);
        if (e.carrying >= 0) {
            stashes[e.carrying].amount = Math.min(100, stashes[e.carrying].amount + E_STEAL[e.type]);
            ev(EV_LOOT_RETURNED, e.carrying, e.x, 1, e.z);
        }
        if (by != null) {
            by.kills++;
            if (head) by.headshots++;
            by.points += pts(melee ? 130 : head ? 100 : 60);
            if (by.powerCd > 0) by.powerCd = Math.max(0, by.powerCd - 0.5f);
        }
        if (e.type == E_GARY || e.type == E_BIGBLUE) {
            for (Player p : players) p.points += pts(500);
            ev(EV_BOSS, 100 + e.type, e.x, 1, e.z);
            if (e.type == E_BIGBLUE) dropPickup(PU_AMMO, e.x, e.z);
            else dropPickup(PU_DOUBLE, e.x, e.z);
        } else if (powerupsThisRound < 4 && rng.nextFloat() < POWERUP_CHANCE && cellAt(e.x, e.z) == C_FLOOR) {
            dropPickup(rng.nextInt(5), e.x, e.z);
        }
    }

    void dropPickup(int type, float x, float z) {
        if (cellAt(x, z) != C_FLOOR) { x = clampInside(x, true); z = clampInside(z, false); }
        Pickup pk = new Pickup();
        pk.type = type; pk.x = x; pk.z = z; pk.t = POWERUP_LIFE;
        pickups.add(pk);
        powerupsThisRound++;
        ev(EV_PU_SPAWN, type, x, 1, z);
    }

    float clampInside(float v, boolean isX) { return Math.max(1.5f, Math.min((isX ? W : H) - 1.5f, v)); }

    // ================================================================ enemies
    void updateSpawning() {
        if (breakT > 0 || toSpawn <= 0) return;
        spawnT -= DT;
        int cap = Math.min(36, 16 + 5 * humansAndBots());
        if (spawnT > 0 || enemies.size() >= cap) return;
        spawnT = Math.max(0.35f, 2.0f - round * 0.1f) * (0.6f + rng.nextFloat() * 0.8f) / (0.7f + 0.3f * humansAndBots());
        int type = spawnQueue.remove(0);
        toSpawn = spawnQueue.size();
        spawnedRound++;
        // window near a random living player
        ArrayList<Window> act = new ArrayList<>();
        for (Window w : windows) if (roomOpen[w.room]) act.add(w);
        if (act.isEmpty()) return;
        Player anchor = null;
        ArrayList<Player> alive = new ArrayList<>();
        for (Player p : players) if (p.state == ALIVE) alive.add(p);
        if (!alive.isEmpty()) anchor = alive.get(rng.nextInt(alive.size()));
        if (anchor != null) {
            final float ax = anchor.x, az = anchor.z;
            act.sort((a, b) -> Float.compare(dist2(a.inX, a.inZ, ax, az), dist2(b.inX, b.inZ, ax, az)));
        }
        Window w = act.get(rng.nextInt(Math.min(3, act.size())));
        Enemy e = new Enemy();
        e.id = nextEnemyId++;
        e.type = type;
        e.window = windows.indexOf(w);
        float side = (rng.nextFloat() - 0.5f) * 5f;
        e.x = w.outX + w.ox * (5 + rng.nextFloat() * 3) + (w.oz != 0 ? side : 0);
        e.z = w.outZ + w.oz * (5 + rng.nextFloat() * 3) + (w.ox != 0 ? side : 0);
        float hp = baseHp(round) * E_HPM[type] * DIFF_HP[difficulty];
        if (type == E_GARY || type == E_BIGBLUE) hp *= (0.35f + 0.65f * (humansAndBots() - 1) + (humansAndBots() > 1 ? 0.35f : 0));
        e.hp = e.maxHp = hp;
        boolean run = mutator(MU_SPRINT) || difficulty == 3 || rng.nextFloat() < Math.min(0.85f, (round - 2) * 0.12f);
        switch (type) {
            case E_SUGAR: e.speed = 5.0f; break;
            case E_GRABBER: e.speed = 3.3f; break;
            case E_BRUTE: e.speed = 1.8f; break;
            case E_GARY: e.speed = 3.6f; break;
            case E_BIGBLUE: e.speed = 2.1f; e.chargeCd = 5; break;
            default: e.speed = run ? 3.7f + rng.nextFloat() * 0.4f : 1.4f + rng.nextFloat() * 0.4f;
        }
        e.attackCd = 0.5f;
        enemies.add(e);
        if (type == E_GARY || type == E_BIGBLUE) ev(EV_BOSS, type, e.x, 1, e.z);
    }

    void updateEnemies() {
        // separation
        for (int i = 0; i < enemies.size(); i++) {
            Enemy a = enemies.get(i);
            if (a.state != ES_INSIDE && a.state != ES_OUTSIDE) continue;
            for (int j = i + 1; j < enemies.size(); j++) {
                Enemy b = enemies.get(j);
                if (b.state != a.state) continue;
                float dx = b.x - a.x, dz = b.z - a.z;
                float rr = E_RADIUS[a.type] + E_RADIUS[b.type];
                float d2 = dx * dx + dz * dz;
                if (d2 < rr * rr && d2 > 1e-6f) {
                    float d = (float) Math.sqrt(d2), push = (rr - d) * 0.5f;
                    dx /= d; dz /= d;
                    moveEnemy(a, -dx * push, -dz * push);
                    moveEnemy(b, dx * push, dz * push);
                }
            }
        }
        for (int i = enemies.size() - 1; i >= 0; i--) {
            if (i >= enemies.size()) continue;
            Enemy e = enemies.get(i);
            if (e.hurtT > 0) e.hurtT -= DT;
            if (e.attackCd > 0) e.attackCd -= DT;
            float slowMul = e.slow > 0 ? 0.45f : 1f;
            e.slow = 0;
            if (e.stun > 0) { e.stun -= DT; continue; }
            float sp = e.speed * slowMul;
            Window w = windows.get(e.window);
            switch (e.state) {
                case ES_OUTSIDE: {
                    moveToward(e, w.outX, w.outZ, sp, false);
                    if (dist2(e.x, e.z, w.outX, w.outZ) < 0.8f * 0.8f) { e.state = ES_WINDOW; e.timer = TEAR_TIME * 0.6f; }
                    break;
                }
                case ES_WINDOW: {
                    Player near = nearestPlayer(w.inX, w.inZ, 1.3f);
                    if (near != null && e.attackCd <= 0 && w.boards > 0) { attack(e, near); e.attackCd = ATTACK_CD * 1.6f; break; }
                    if (w.boards > 0) {
                        e.timer -= DT * (mutator(MU_GLASS) ? 2 : 1) * (e.type == E_BRUTE || e.type == E_BIGBLUE ? 3 : 1);
                        if (e.timer <= 0) {
                            e.timer = TEAR_TIME;
                            w.boards--;
                            ev(EV_BOARD_BREAK, e.window, w.cx + 0.5f, 1.2f, w.cz + 0.5f);
                        }
                    } else {
                        e.state = ES_CLIMB; e.timer = 0; e.sx = e.x; e.sz = e.z;
                    }
                    break;
                }
                case ES_CLIMB: {
                    e.timer += DT / 0.8f;
                    float t = Math.min(1, e.timer);
                    e.x = e.sx + (w.inX - e.sx) * t;
                    e.z = e.sz + (w.inZ - e.sz) * t;
                    e.y = (float) Math.sin(t * Math.PI) * 0.6f;
                    if (t >= 1) { e.state = ES_INSIDE; e.y = 0; }
                    break;
                }
                case ES_INSIDE:
                    e.lifeT += DT;
                    if (e.lifeT > 75 && e.carrying < 0) { // stuck somewhere: send it back out a window
                        Window best = null;
                        for (Window ww : windows) if (roomOpen[ww.room] && (best == null || dist2(e.x, e.z, ww.inX, ww.inZ) < dist2(e.x, e.z, best.inX, best.inZ))) best = ww;
                        if (best != null) { e.window = windows.indexOf(best); e.state = ES_OUTSIDE; e.x = best.outX + best.ox * 3; e.z = best.outZ + best.oz * 3; e.lifeT = 0; }
                        break;
                    }
                    updateInside(e, sp);
                    break;
            }
        }
    }

    void updateInside(Enemy e, float sp) {
        // lure
        Proj loaf = null;
        for (Proj p : projs) if (p.kind == 2 && p.landed && dist2(p.x, p.z, e.x, e.z) < 14 * 14) loaf = p;
        if (loaf != null && e.type != E_BIGBLUE) {
            moveToward(e, loaf.x, loaf.z, sp, true);
            return;
        }
        // big blue charge
        if (e.type == E_BIGBLUE) {
            if (e.chargeT > 0) {
                e.chargeT -= DT;
                float before = e.x + e.z;
                moveEnemy(e, e.cdx * 9 * DT, e.cdz * 9 * DT);
                for (Player p : players) {
                    if (p.state != ALIVE) continue;
                    if (dist2(p.x, p.z, e.x, e.z) < 1.6f * 1.6f && e.attackCd <= 0) {
                        hurt(p, 60 * DIFF_DMG[difficulty]);
                        moveCircle(p, e.cdx * 1.5f, e.cdz * 1.5f, PLAYER_R, true);
                        e.attackCd = 1.2f;
                        e.chargeT = 0;
                    }
                }
                if (Math.abs(e.x + e.z - before) < 0.01f) e.chargeT = 0; // hit a wall
                return;
            }
            e.chargeCd -= DT;
            if (e.chargeCd <= 0) {
                Player t = nearestPlayer(e.x, e.z, 13);
                if (t != null && los(e.x, e.z, t.x, t.z)) {
                    float dx = t.x - e.x, dz = t.z - e.z, d = (float) Math.sqrt(dx * dx + dz * dz);
                    e.cdx = dx / d; e.cdz = dz / d; e.chargeT = 1.1f; e.chargeCd = 6.5f;
                    ev(EV_CHARGE, e.id, e.x, 2, e.z);
                    return;
                }
                e.chargeCd = 1;
            }
        }
        boolean grabber = E_STEAL[e.type] > 0;
        if (grabber && e.carrying >= 0) {
            // flee to an exit
            for (Window w : windows) {
                if (roomOpen[w.room] && dist2(e.x, e.z, w.inX, w.inZ) < 0.6f * 0.6f) {
                    ev(EV_LOOT_ESCAPED, e.carrying, e.x, 1, e.z);
                    enemies.remove(e);
                    return;
                }
            }
            followField(e, fExit, sp * 0.8f, null);
            return;
        }
        if (grabber) {
            int best = -1, bd = Integer.MAX_VALUE;
            int ci = cidx(e.x, e.z);
            for (int s = 0; s < 3; s++) {
                if (stashes[s].amount <= 0 || !roomOpen[stashes[s].room] || ci < 0) continue;
                int d = fStash[s][ci];
                if (d >= 0 && d < bd) { bd = d; best = s; }
            }
            if (best >= 0) {
                Stash st = stashes[best];
                if (dist2(e.x, e.z, st.x, st.z) < 1.1f * 1.1f) {
                    float take = Math.min(st.amount, E_STEAL[e.type]);
                    st.amount -= take;
                    e.carrying = best;
                    ev(EV_LOOT_STOLEN, best, st.x, 1, st.z);
                    return;
                }
                Player blocker = nearestPlayer(e.x, e.z, REACH);
                if (blocker != null && e.attackCd <= 0) { attack(e, blocker); return; }
                followField(e, fStash[best], sp, new float[]{st.x, st.z});
                return;
            }
        }
        Player t = nearestPlayer(e.x, e.z, 999);
        if (t == null) { moveToward(e, 18.5f, 18.5f, sp * 0.5f, true); return; }
        float d2 = dist2(e.x, e.z, t.x, t.z);
        float reach = REACH + E_RADIUS[e.type] - 0.38f;
        if (d2 < reach * reach) {
            if (e.attackCd <= 0) attack(e, t);
            return;
        }
        followField(e, fPlayers, sp, new float[]{t.x, t.z});
    }

    void attack(Enemy e, Player p) {
        e.attackCd = ATTACK_CD;
        e.lifeT = 0;
        hurt(p, BASE_HIT * E_HIT[e.type] * DIFF_DMG[difficulty]);
    }

    void hurt(Player p, float dmg) {
        if (p.state != ALIVE || time - p.lastHurt < IFRAMES) return;
        p.hp -= dmg;
        p.lastHurt = time;
        ev(EV_HURT, p.id, p.x, 1.4f, p.z);
        if (p.hp <= 0) {
            p.hp = 0;
            p.state = DOWNED;
            p.bleed = BLEED;
            p.downs++;
            p.reloadT = 0;
            p.reviveProg = 0;
            int humansAlive = 0;
            for (Player q : players) if (q != p && q.state == ALIVE) humansAlive++;
            if (p.has(PK_TEA) && humansAlive == 0 && p.selfRevives < 3) { p.selfReviveT = 4f; p.selfRevives++; }
            p.perks = 0; p.maxHp = MAX_HP;
            ev(EV_DOWNED, p.id, p.x, 0.5f, p.z);
        }
    }

    Player nearestPlayer(float x, float z, float max) {
        Player best = null;
        float bd = max * max;
        for (Player p : players) {
            if (p.state != ALIVE) continue;
            float d = dist2(x, z, p.x, p.z);
            if (d < bd) { bd = d; best = p; }
        }
        return best;
    }

    int cidx(float x, float z) {
        int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
        if (cx < 0 || cz < 0 || cx >= W || cz >= H) return -1;
        return cx + cz * W;
    }

    static final int[] DX8 = {1, -1, 0, 0, 1, 1, -1, -1}, DZ8 = {0, 0, 1, -1, 1, -1, 1, -1};

    void followField(Enemy e, int[] field, float sp, float[] goal) {
        int cx = (int) Math.floor(e.x), cz = (int) Math.floor(e.z);
        int ci = cidx(e.x, e.z);
        int here = ci >= 0 ? field[ci] : -1;
        if (here < 0) { if (goal != null) moveToward(e, goal[0], goal[1], sp, true); return; }
        if (here <= 1 && goal != null) { moveToward(e, goal[0], goal[1], sp, true); return; }
        int bx = -1, bz = -1, bd = here;
        for (int k = 0; k < 8; k++) {
            int nx = cx + DX8[k], nz = cz + DZ8[k];
            if (!walk(nx, nz)) continue;
            if (k >= 4 && (!walk(cx + DX8[k], cz) || !walk(cx, cz + DZ8[k]))) continue;
            int d = field[nx + nz * W];
            if (d >= 0 && d < bd) { bd = d; bx = nx; bz = nz; }
        }
        if (bx < 0) {
            if (goal != null) moveToward(e, goal[0], goal[1], sp, true);
            else moveToward(e, cx + 0.5f, cz + 0.5f, sp, true);
            return;
        }
        moveToward(e, bx + 0.5f, bz + 0.5f, sp, true);
    }

    /** returns true when arrived */
    boolean moveToward(Enemy e, float tx, float tz, float sp, boolean collide) {
        float dx = tx - e.x, dz = tz - e.z;
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        float stepLen = sp * DT;
        if (d <= stepLen) {
            if (collide) moveEnemy(e, dx, dz); else { e.x = tx; e.z = tz; }
            return true;
        }
        float mx = dx / d * stepLen, mz = dz / d * stepLen;
        if (collide) moveEnemy(e, mx, mz); else { e.x += mx; e.z += mz; }
        return false;
    }

    void moveEnemy(Enemy e, float dx, float dz) {
        if (e.state != ES_INSIDE) { e.x += dx; e.z += dz; return; }
        float r = Math.min(0.45f, E_RADIUS[e.type]);
        float[] pos = {e.x, e.z};
        collideMove(pos, dx, dz, r, true);
        e.x = pos[0]; e.z = pos[1];
    }

    void moveCircle(Player p, float dx, float dz, float r, boolean inside) {
        float[] pos = {p.x, p.z};
        collideMove(pos, dx, dz, r, true);
        p.x = pos[0]; p.z = pos[1];
    }

    final float[] tmp2 = new float[2];

    /** Axis-separated move with circle-vs-cell resolution. Out-of-house counts as solid for walkers inside. */
    void collideMove(float[] pos, float dx, float dz, float r, boolean blockOutside) {
        float big = Math.max(Math.abs(dx), Math.abs(dz));
        if (big > 0.25f) { // long shoves (Big Blue's charge) go in small steps so nobody tunnels through a wall
            int n = (int) Math.ceil(big / 0.25f);
            for (int i = 0; i < n; i++) collideMove(pos, dx / n, dz / n, r, blockOutside);
            return;
        }
        pos[0] += dx;
        resolve(pos, r, blockOutside);
        pos[1] += dz;
        resolve(pos, r, blockOutside);
    }

    void resolve(float[] pos, float r, boolean blockOutside) {
        int cx0 = (int) Math.floor(pos[0] - r), cx1 = (int) Math.floor(pos[0] + r);
        int cz0 = (int) Math.floor(pos[1] - r), cz1 = (int) Math.floor(pos[1] + r);
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) {
                boolean s = solid(cx, cz) || (blockOutside && (cx < 0 || cz < 0 || cx >= W || cz >= H));
                if (!s) continue;
                float nx = Math.max(cx, Math.min(pos[0], cx + 1)), nz = Math.max(cz, Math.min(pos[1], cz + 1));
                float ddx = pos[0] - nx, ddz = pos[1] - nz;
                float d2 = ddx * ddx + ddz * ddz;
                if (d2 >= r * r) continue;
                if (d2 < 1e-8f) { // centre inside the cell: push out along shortest axis
                    float l = pos[0] - cx, rgt = cx + 1 - pos[0], t = pos[1] - cz, b = cz + 1 - pos[1];
                    float m = Math.min(Math.min(l, rgt), Math.min(t, b));
                    if (m == l) pos[0] = cx - r; else if (m == rgt) pos[0] = cx + 1 + r;
                    else if (m == t) pos[1] = cz - r; else pos[1] = cz + 1 + r;
                    continue;
                }
                float d = (float) Math.sqrt(d2);
                pos[0] = nx + ddx / d * r;
                pos[1] = nz + ddz / d * r;
            }
    }

    // ================================================================ flow fields
    void bfs(int[] field, int[] seeds, int nSeeds) {
        java.util.Arrays.fill(field, -1);
        int head = 0, tail = 0;
        for (int i = 0; i < nSeeds; i++) {
            int s = seeds[i];
            if (s < 0 || field[s] == 0) continue;
            field[s] = 0;
            queue[tail++] = s;
        }
        while (head < tail) {
            int c = queue[head++];
            int cx = c % W, cz = c / W;
            for (int k = 0; k < 4; k++) {
                int nx = cx + DX8[k], nz = cz + DZ8[k];
                if (!walk(nx, nz)) continue;
                int n = nx + nz * W;
                if (field[n] >= 0) continue;
                field[n] = field[c] + 1;
                queue[tail++] = n;
            }
        }
    }

    final int[] seeds = new int[64];

    void buildPlayerField() {
        int n = 0;
        for (Player p : players) if (p.state == ALIVE) seeds[n++] = cidx(p.x, p.z);
        bfs(fPlayers, seeds, n);
    }

    void buildStaticFields() {
        for (int s = 0; s < 3; s++) {
            seeds[0] = cidx(stashes[s].x, stashes[s].z);
            bfs(fStash[s], seeds, 1);
        }
        int n = 0;
        for (Window w : windows) if (roomOpen[w.room]) seeds[n++] = cidx(w.inX, w.inZ);
        bfs(fExit, seeds, n);
    }

    /** Next waypoint for a bot walking from a to b inside the house (cell centre), or null. */
    public float[] pathStep(float ax, float az, float bx, float bz) {
        int goal = cidx(bx, bz), start = cidx(ax, az);
        if (goal < 0 || start < 0) return null;
        seeds[0] = goal;
        bfs(fLure, seeds, 1);
        int cx = start % W, cz = start / W;
        int here = fLure[start];
        if (here < 0) return null;
        if (here <= 1) return new float[]{bx, bz};
        int bxC = -1, bzC = -1, bd = here;
        for (int k = 0; k < 8; k++) {
            int nx = cx + DX8[k], nz = cz + DZ8[k];
            if (!walk(nx, nz)) continue;
            if (k >= 4 && (!walk(cx + DX8[k], cz) || !walk(cx, cz + DZ8[k]))) continue;
            int d = fLure[nx + nz * W];
            if (d >= 0 && d < bd) { bd = d; bxC = nx; bzC = nz; }
        }
        if (bxC < 0) return null;
        return new float[]{bxC + 0.5f, bzC + 0.5f};
    }

    // ================================================================ projectiles
    void updateProjs() {
        for (int i = projs.size() - 1; i >= 0; i--) {
            Proj p = projs.get(i);
            p.t += DT;
            if (p.kind == 2 && p.landed) {
                if (p.t >= 6f) { explode(p, true); projs.remove(i); }
                continue;
            }
            p.vy -= (p.kind == 2 ? 14 : 6) * DT;
            float nx = p.x + p.vx * DT, ny = p.y + p.vy * DT, nz = p.z + p.vz * DT;
            boolean boom = false;
            int ci = (int) Math.floor(nx), cj = (int) Math.floor(nz);
            boolean wall = solid(ci, cj) && cell[ci + cj * W] != C_WINDOW && cell[ci + cj * W] != C_PROP;
            if (p.kind == 2) {
                if (wall) { p.vx = -p.vx * 0.3f; p.vz = -p.vz * 0.3f; nx = p.x; nz = p.z; }
                if (ny <= 0.15f) { ny = 0.15f; p.landed = true; p.t = 0; ev(EV_TRAP_PLACE, 2, nx, 0.2f, nz); }
            } else {
                if (wall || ny <= 0 || (ny >= 3 && cellAt(nx, nz) != C_OUT) || p.t > 4) boom = true;
                for (Enemy e : enemies) {
                    if (dist2(nx, nz, e.x, e.z) < (E_RADIUS[e.type] + 0.2f) * (E_RADIUS[e.type] + 0.2f) && ny < e.y + E_HEIGHT[e.type]) { boom = true; break; }
                }
            }
            p.x = nx; p.y = ny; p.z = nz;
            if (boom) { explode(p, false); projs.remove(i); }
        }
    }

    void explode(Proj p, boolean loaf) {
        float r = loaf ? 5f : p.splash;
        float dmg = loaf ? baseHp(round) * 2.5f : p.dmg;
        ev(EV_EXPLODE, loaf ? 2 : p.kind, p.x, Math.max(0.3f, p.y), p.z);
        Player by = find(p.owner);
        for (int i = enemies.size() - 1; i >= 0; i--) {
            if (i >= enemies.size()) continue;
            Enemy e = enemies.get(i);
            float d = (float) Math.sqrt(dist2(p.x, p.z, e.x, e.z));
            if (d > r + E_RADIUS[e.type]) continue;
            if (!loaf && !los(p.x, p.z, e.x, e.z)) continue;
            damage(e, dmg * (1 - 0.5f * Math.min(1, d / r)), by, false, false);
        }
        if (!loaf && by != null && by.state == ALIVE && dist2(by.x, by.z, p.x, p.z) < 2 * 2) hurt(by, 20);
    }

    // ================================================================ traps
    void placeTrap(Player p, int type) {
        int cost = type == 0 ? LEGO_COST : MOUSE_COST;
        if (traps.size() >= MAX_TRAPS || cellAt(p.x, p.z) != C_FLOOR) return;
        if (p.points < cost) { ev(EV_NO_MONEY, p.id, p.x, 1, p.z); return; }
        p.points -= cost;
        Trap t = new Trap();
        t.type = type;
        t.x = (float) Math.floor(p.x) + 0.5f; t.z = (float) Math.floor(p.z) + 0.5f;
        t.t = type == 0 ? 45 : 999;
        traps.add(t);
        ev(EV_TRAP_PLACE, type, t.x, 0, t.z);
    }

    void updateTraps() {
        for (int i = traps.size() - 1; i >= 0; i--) {
            Trap t = traps.get(i);
            t.t -= DT;
            boolean gone = t.t <= 0;
            for (int j = enemies.size() - 1; j >= 0 && !gone; j--) {
                if (j >= enemies.size()) continue;
                Enemy e = enemies.get(j);
                if (e.state != ES_INSIDE) continue;
                if (Math.abs(e.x - t.x) > 1.5f || Math.abs(e.z - t.z) > 1.5f) continue;
                if (t.type == 0) {
                    e.slow = 1;
                    damage(e, Math.max(25, baseHp(round) * 0.08f) * DT, null, false, false);
                } else if (Math.abs(e.x - t.x) < 0.7f && Math.abs(e.z - t.z) < 0.7f) {
                    boolean boss = e.type == E_GARY || e.type == E_BIGBLUE;
                    ev(EV_TRAP_SNAP, 1, t.x, 0.3f, t.z);
                    damage(e, boss ? e.maxHp * 0.25f : e.hp + 1, null, false, false);
                    gone = true;
                }
            }
            if (gone) traps.remove(i);
        }
    }

    // ================================================================ powers
    void usePower(Player p) {
        p.powerCd = POWER_CD[p.chr];
        ev(EV_POWER, p.chr * 16 + p.id, p.x, 1, p.z);
        switch (p.chr) {
            case SAM: {
                Turret t = new Turret();
                t.owner = p.id; t.x = p.x + (float) Math.sin(p.yaw) * 0.8f; t.z = p.z + (float) Math.cos(p.yaw) * 0.8f;
                if (solid((int) Math.floor(t.x), (int) Math.floor(t.z))) { t.x = p.x; t.z = p.z; }
                t.t = 15;
                turrets.add(t);
                break;
            }
            case JACK: {
                Yuri y = new Yuri();
                y.owner = p.id; y.x = p.x; y.z = p.z; y.t = 8;
                yuris.add(y);
                break;
            }
            case JUICE: {
                for (Player q : players) {
                    if (dist2(p.x, p.z, q.x, q.z) > 12 * 12) continue;
                    if (q.state == DOWNED) revive(q);
                    if (q.state == ALIVE) { q.hp = q.maxHp; q.regenBuff = 10; }
                }
                break;
            }
            case MOLLY: {
                Proj l = new Proj();
                l.kind = 2; l.owner = p.id;
                float cp = (float) Math.cos(p.pitch);
                l.x = p.x; l.y = p.y + 1.4f; l.z = p.z;
                l.vx = (float) Math.sin(p.yaw) * 9 * cp; l.vz = (float) Math.cos(p.yaw) * 9 * cp; l.vy = 4 + (float) Math.sin(p.pitch) * 6;
                projs.add(l);
                break;
            }
        }
    }

    void updatePowers() {
        for (int i = turrets.size() - 1; i >= 0; i--) {
            Turret t = turrets.get(i);
            t.t -= DT; t.cd -= DT;
            if (t.t <= 0) { turrets.remove(i); continue; }
            if (t.cd > 0) continue;
            Enemy best = null;
            float bd = 18 * 18;
            for (Enemy e : enemies) {
                if (e.state == ES_OUTSIDE) continue;
                float d = dist2(t.x, t.z, e.x, e.z);
                if (d < bd && los(t.x, t.z, e.x, e.z)) { bd = d; best = e; }
            }
            if (best != null) {
                t.cd = 0.22f;
                t.aimX = best.x; t.aimZ = best.z;
                ev(EV_TURRET, 0, t.x, 0.9f, t.z);
                ev(EV_HIT, 0, best.x, best.y + 1.2f, best.z);
                damage(best, Math.max(45, baseHp(round) * 0.18f), find(t.owner), false, false);
            }
        }
        for (int i = yuris.size() - 1; i >= 0; i--) {
            Yuri y = yuris.get(i);
            y.t -= DT;
            Player owner = find(y.owner);
            Enemy target = null;
            for (Enemy e : enemies) if (e.id == y.target) target = e;
            if (target == null && y.hits < 6) {
                float bd = 14 * 14;
                for (Enemy e : enemies) {
                    if (e.state == ES_OUTSIDE) continue;
                    float d = dist2(y.x, y.z, e.x, e.z);
                    if (d < bd) { bd = d; target = e; }
                }
                y.target = target != null ? target.id : -1;
            }
            if (target != null) {
                float dx = target.x - y.x, dz = target.z - y.z, d = (float) Math.sqrt(dx * dx + dz * dz);
                if (d < 0.6f) {
                    y.hits++;
                    y.target = -1;
                    target.stun = Math.max(target.stun, 2);
                    ev(EV_CLAW, 0, target.x, 1.0f, target.z);
                    damage(target, baseHp(round) * 1.2f, owner, false, false);
                } else { y.x += dx / d * 13 * DT; y.z += dz / d * 13 * DT; }
            } else if (owner != null) {
                float dx = owner.x - y.x, dz = owner.z - y.z, d = (float) Math.sqrt(dx * dx + dz * dz);
                if (d < 0.8f || y.t <= 0) { yuris.remove(i); continue; }
                y.x += dx / d * 13 * DT; y.z += dz / d * 13 * DT;
            } else { yuris.remove(i); continue; }
            if (y.t < -3) yuris.remove(i);
        }
    }

    // ================================================================ pickups
    void updatePickups() {
        for (int i = pickups.size() - 1; i >= 0; i--) {
            Pickup pk = pickups.get(i);
            pk.t -= DT;
            if (pk.t <= 0) { pickups.remove(i); continue; }
            for (Player p : players) {
                if (p.state != ALIVE || dist2(p.x, p.z, pk.x, pk.z) > 1.1f * 1.1f) continue;
                grab(pk.type, p);
                pickups.remove(i);
                break;
            }
        }
    }

    void grab(int type, Player by) {
        ev(EV_PU_GRAB, type, by.x, 1, by.z);
        switch (type) {
            case PU_AMMO:
                for (Player p : players)
                    for (int s = 0; s < 3; s++) if (p.weapons[s] >= 0) p.res[s] = resOf(p.weapons[s], p.upg[s]);
                break;
            case PU_INSTA: instaT = POWERUP_TIME; break;
            case PU_DOUBLE: doubleT = POWERUP_TIME; break;
            case PU_NUKE:
                for (int i = enemies.size() - 1; i >= 0; i--) {
                    Enemy e = enemies.get(i);
                    if (e.type == E_GARY || e.type == E_BIGBLUE) continue;
                    kill(e, null, false, false);
                }
                for (Player p : players) p.points += pts(400);
                break;
            case PU_CARPENTER:
                for (Window w : windows) w.boards = BOARDS;
                for (Player p : players) p.points += pts(200);
                break;
        }
    }

    // ================================================================ mystery box
    void updateBox() {
        if (boxState == 1) {
            boxT -= DT;
            if (boxT <= 0) {
                Player p = find(boxFor);
                if (boxUses >= boxMoveAt && boxSpots.size() > 1) {
                    boxState = 3; boxT = 5; boxWeapon = -1;
                    if (p != null) p.points += BOX_COST;
                    Fixture f = boxSpots.get(boxSpot);
                    ev(EV_BOX_MOVE, 0, f.x, 1, f.z);
                } else {
                    int w;
                    int tries = 0;
                    do { w = BOX_POOL[rng.nextInt(BOX_POOL.length)]; tries++; }
                    while (p != null && slotOf(p, w) >= 0 && tries < 20);
                    boxWeapon = w; boxState = 2; boxT = 9;
                    Fixture f = boxSpots.get(boxSpot);
                    ev(EV_BOX_RESULT, w, f.x, 1, f.z);
                }
            }
        } else if (boxState == 2) {
            boxT -= DT;
            if (boxT <= 0) { boxState = 0; boxFor = -1; }
        } else if (boxState == 3) {
            boxT -= DT;
            if (boxT <= 0) {
                ArrayList<Integer> opts = new ArrayList<>();
                for (int i = 0; i < boxSpots.size(); i++) if (i != boxSpot && roomOpen[boxSpots.get(i).room]) opts.add(i);
                if (opts.isEmpty()) for (int i = 0; i < boxSpots.size(); i++) if (i != boxSpot) opts.add(i);
                boxSpot = opts.get(rng.nextInt(opts.size()));
                boxState = 0; boxUses = 0; boxMoveAt = 6 + rng.nextInt(7); boxFor = -1;
            }
        }
    }

    public static float dist2(float ax, float az, float bx, float bz) {
        float dx = ax - bx, dz = az - bz;
        return dx * dx + dz * dz;
    }

    public int alivePlayers() {
        int n = 0;
        for (Player p : players) if (p.state == ALIVE) n++;
        return n;
    }

    public int enemiesLeft() { return toSpawn + enemies.size(); }

    // ================================================================ snapshot
    public void write(DataOutputStream o) throws IOException {
        o.writeByte(phase); o.writeShort(round); o.writeByte(difficulty); o.writeByte(mutators);
        o.writeShort(toSpawn); o.writeFloat(breakT); o.writeFloat(introT); o.writeFloat(instaT); o.writeFloat(doubleT);
        o.writeFloat(time); o.writeInt(totalKills); o.writeByte(overReason);
        int dm = 0;
        for (int i = 0; i < doors.size(); i++) if (doors.get(i).open) dm |= 1 << i;
        o.writeByte(dm);
        for (Window w : windows) o.writeByte(w.boards);
        for (Stash s : stashes) o.writeFloat(s.amount);
        o.writeByte(boxSpot); o.writeByte(boxState); o.writeFloat(boxT); o.writeByte(boxWeapon); o.writeByte(boxFor);
        o.writeByte(players.size());
        for (Player p : players) {
            o.writeByte(p.id); o.writeUTF(p.name); o.writeByte(p.chr); o.writeBoolean(p.bot); o.writeBoolean(p.connected);
            o.writeFloat(p.x); o.writeFloat(p.y); o.writeFloat(p.z); o.writeFloat(p.yaw); o.writeFloat(p.pitch);
            o.writeFloat(p.hp); o.writeFloat(p.maxHp); o.writeByte(p.state); o.writeFloat(p.bleed); o.writeFloat(p.reviveProg);
            o.writeInt(p.points); o.writeShort(p.kills); o.writeShort(p.downs); o.writeShort(p.headshots); o.writeShort(p.revives);
            for (int s = 0; s < 3; s++) { o.writeByte(p.weapons[s]); o.writeBoolean(p.upg[s]); o.writeShort(p.mag[s]); o.writeShort(p.res[s]); }
            o.writeByte(p.cur); o.writeFloat(p.reloadT); o.writeByte(p.perks); o.writeFloat(p.powerCd); o.writeFloat(p.selfReviveT);
        }
        o.writeShort(enemies.size());
        for (Enemy e : enemies) {
            o.writeInt(e.id); o.writeByte(e.type); o.writeByte(e.state); o.writeFloat(e.x); o.writeFloat(e.y); o.writeFloat(e.z);
            o.writeFloat(e.hp); o.writeFloat(e.maxHp); o.writeByte(e.carrying); o.writeFloat(e.stun); o.writeFloat(e.hurtT);
            o.writeFloat(e.chargeT);
        }
        o.writeByte(traps.size());
        for (Trap t : traps) { o.writeByte(t.type); o.writeFloat(t.x); o.writeFloat(t.z); o.writeFloat(t.t); }
        o.writeByte(pickups.size());
        for (Pickup t : pickups) { o.writeByte(t.type); o.writeFloat(t.x); o.writeFloat(t.z); o.writeFloat(t.t); }
        o.writeByte(projs.size());
        for (Proj t : projs) { o.writeByte(t.kind); o.writeFloat(t.x); o.writeFloat(t.y); o.writeFloat(t.z); o.writeBoolean(t.landed); o.writeFloat(t.t); }
        o.writeByte(turrets.size());
        for (Turret t : turrets) { o.writeFloat(t.x); o.writeFloat(t.z); o.writeFloat(t.t); o.writeFloat(t.aimX); o.writeFloat(t.aimZ); }
        o.writeByte(yuris.size());
        for (Yuri t : yuris) { o.writeFloat(t.x); o.writeFloat(t.z); }
    }

    public void writeEvents(DataOutputStream o, ArrayList<Event> evs) throws IOException {
        o.writeShort(evs.size());
        for (Event e : evs) { o.writeByte(e.type); o.writeShort(e.a); o.writeFloat(e.x); o.writeFloat(e.y); o.writeFloat(e.z); }
    }

    public void readEvents(DataInputStream in) throws IOException {
        int n = in.readShort();
        for (int i = 0; i < n; i++) {
            Event e = new Event();
            e.type = in.readByte(); e.a = in.readShort(); e.x = in.readFloat(); e.y = in.readFloat(); e.z = in.readFloat();
            events.add(e);
        }
    }

    public void read(DataInputStream in) throws IOException {
        phase = in.readByte(); round = in.readShort(); difficulty = in.readByte(); mutators = in.readByte();
        toSpawn = in.readShort(); breakT = in.readFloat(); introT = in.readFloat(); instaT = in.readFloat(); doubleT = in.readFloat();
        time = in.readFloat(); totalKills = in.readInt(); overReason = in.readByte();
        int dm = in.readByte();
        for (int i = 0; i < doors.size(); i++) {
            Door d = doors.get(i);
            boolean open = (dm & (1 << i)) != 0;
            if (open != d.open) {
                d.open = open;
                for (int[] c : d.cells) cell[c[0] + c[1] * W] = open ? C_FLOOR : C_DOOR;
                roomOpen[d.room] = open;
            }
        }
        for (Window w : windows) w.boards = in.readByte();
        for (Stash s : stashes) s.amount = in.readFloat();
        boxSpot = in.readByte(); boxState = in.readByte(); boxT = in.readFloat(); boxWeapon = in.readByte(); boxFor = in.readByte();
        int np = in.readByte();
        while (players.size() > np) players.remove(players.size() - 1);
        while (players.size() < np) players.add(new Player());
        for (Player p : players) {
            p.id = in.readByte(); p.name = in.readUTF(); p.chr = in.readByte(); p.bot = in.readBoolean(); p.connected = in.readBoolean();
            p.x = in.readFloat(); p.y = in.readFloat(); p.z = in.readFloat(); p.yaw = in.readFloat(); p.pitch = in.readFloat();
            p.hp = in.readFloat(); p.maxHp = in.readFloat(); p.state = in.readByte(); p.bleed = in.readFloat(); p.reviveProg = in.readFloat();
            p.points = in.readInt(); p.kills = in.readShort(); p.downs = in.readShort(); p.headshots = in.readShort(); p.revives = in.readShort();
            for (int s = 0; s < 3; s++) { p.weapons[s] = in.readByte(); p.upg[s] = in.readBoolean(); p.mag[s] = in.readShort(); p.res[s] = in.readShort(); }
            p.cur = in.readByte(); p.reloadT = in.readFloat(); p.perks = in.readByte(); p.powerCd = in.readFloat(); p.selfReviveT = in.readFloat();
        }
        int ne = in.readShort();
        while (enemies.size() > ne) enemies.remove(enemies.size() - 1);
        while (enemies.size() < ne) enemies.add(new Enemy());
        for (Enemy e : enemies) {
            e.id = in.readInt(); e.type = in.readByte(); e.state = in.readByte(); e.x = in.readFloat(); e.y = in.readFloat(); e.z = in.readFloat();
            e.hp = in.readFloat(); e.maxHp = in.readFloat(); e.carrying = in.readByte(); e.stun = in.readFloat(); e.hurtT = in.readFloat();
            e.chargeT = in.readFloat();
        }
        int n = in.readByte();
        traps.clear();
        for (int i = 0; i < n; i++) { Trap t = new Trap(); t.type = in.readByte(); t.x = in.readFloat(); t.z = in.readFloat(); t.t = in.readFloat(); traps.add(t); }
        n = in.readByte();
        pickups.clear();
        for (int i = 0; i < n; i++) { Pickup t = new Pickup(); t.type = in.readByte(); t.x = in.readFloat(); t.z = in.readFloat(); t.t = in.readFloat(); pickups.add(t); }
        n = in.readByte();
        projs.clear();
        for (int i = 0; i < n; i++) { Proj t = new Proj(); t.kind = in.readByte(); t.x = in.readFloat(); t.y = in.readFloat(); t.z = in.readFloat(); t.landed = in.readBoolean(); t.t = in.readFloat(); projs.add(t); }
        n = in.readByte();
        turrets.clear();
        for (int i = 0; i < n; i++) { Turret t = new Turret(); t.x = in.readFloat(); t.z = in.readFloat(); t.t = in.readFloat(); t.aimX = in.readFloat(); t.aimZ = in.readFloat(); turrets.add(t); }
        n = in.readByte();
        yuris.clear();
        for (int i = 0; i < n; i++) { Yuri t = new Yuri(); t.x = in.readFloat(); t.z = in.readFloat(); yuris.add(t); }
    }
}
