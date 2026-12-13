# Building the 3D characters (Hunyuan3D + Mixamo)

The game already loads animated 3D characters. Save a `.glb` file with the right name into `assets/models/` and that character stops being a flat cartoon cutout and becomes a walking, punching, dying 3D model. Any character without a file stays a cutout, so you can do them one at a time.

**The route:** a reference picture → **Hunyuan3D** turns it into a textured 3D model → **Blender** cleans it up → **Mixamo** adds a skeleton and animations → Blender combines the animations into one `.glb`.

**What you need (all free):**
- A **Tencent Hunyuan 3D Global** account: 20 free generations a day. Search "Tencent Hunyuan 3D Global" to find the official site.
- An **Adobe account** for Mixamo (mixamo.com).
- **Blender** 4.2 or newer (blender.org).
- Any AI image generator (ChatGPT, Gemini and so on) for the reference pictures of Big Blue, Gary and the cousins.

**Time:** about 2 hours for the first character while you learn it, then 30–45 minutes each.

**Order:** do a cousin first (`goon.glb`). Cousins show up in round 1, so you can test right away. Then Big Blue, then Gary.

## The files the game looks for

| File in `assets/models/` | Who | Height in game |
| --- | --- | --- |
| `goon.glb` | The cousins (one model used for all of them) | 1.8 m |
| `bigblue.glb` | Big Blue | 2.4 m (big on purpose: she's the boss) |
| `gary.glb` | Gary, her husband | 1.95 m |
| `grabber.glb` | Sticky Fingers (the thief) | 1.7 m |
| `sugar.glb` | Sugar Rush (small and fast) | 1.35 m |
| `brute.glb` | Blueberry Brute | 2.4 m |
| `sam.glb`, `jack.glb`, `juice.glb`, `molly.glb` | Your teammates, as other players see them (optional) | 1.8 m |

Size doesn't matter when you make the model. The game measures it and scales it to the height above. To change a height, edit `assets/models/models.properties` (for example `bigblue.height=2.2`).

## The animation names

The game picks animations by name. An action matches if its name *contains* the word, so `walk` matches `walk`, `Walk` and `fat_walk`.

| Name | When the game plays it | Needed? |
| --- | --- | --- |
| `idle` | Standing still | Yes |
| `walk` | Moving slowly. Plays faster the faster they move. | Yes |
| `run` | Moving fast: running cousins, Big Blue's charge | Recommended (falls back to walk) |
| `attack` | Hitting a player, or ripping boards off a window | Yes |
| `death` | Dying. The body stays about 2.5 s, then sinks into the floor. | Recommended (without it the body just vanishes) |
| `hit` or `stun` | Stunned by Yuri or the Glitter Cannon | Optional (falls back to idle) |
| `climb` | Climbing in through a window | Optional (falls back to walk) |
| `downed` | A teammate who's down (teammate models only) | Optional (falls back to death) |

---

## Step 1: Make the reference picture

Hunyuan3D builds the model from one picture, and the picture decides most of the quality. For a character that Mixamo can rig, the picture needs:

- **The whole body in frame**, head to feet, facing the camera.
- **An A-pose:** standing straight, arms held out about 30–45° from the body, hands open, legs a little apart. Arms touching the body get fused to it in 3D and can't be animated.
- **A plain light-grey background** and flat, even lighting with no strong shadows.
- **Nothing in the hands**, and no hair, dress or coat covering the arms.

Paste one of these prompts into your AI image generator. Make a few and pick the cleanest:

**Big Blue**
> Full-body 3D game character reference, front view. A large, heavyset Southern woman in her 50s with big teased bleached-blonde hair full of pink curlers, a bright blue polka-dot Sunday dress with a white collar, pink flip-flops, blue eyeshadow and red lipstick, scowling. Standing in an A-pose: arms held out 40 degrees from the body, palms down, feet shoulder-width apart, nothing in her hands. Plain light grey background, flat even studio lighting, no shadows, realistic stylized look.

**Gary**
> Full-body 3D game character reference, front view. A heavyset redneck man in his 50s with a big beer belly, scruffy brown beard and a mullet, a red trucker cap, a white tank top under faded denim overalls, and brown work boots, grinning. Standing in an A-pose: arms held out 40 degrees from the body, palms down, feet shoulder-width apart, nothing in his hands. Plain light grey background, flat even studio lighting, no shadows, realistic stylized look.

**Cousin** (`goon.glb`)
> Full-body 3D game character reference, front view. A scrawny rural guy in his 20s with a patchy beard, a red-and-black plaid flannel shirt, jeans with holes, a green trucker cap and muddy sneakers, looking menacing. Standing in an A-pose: arms held out 40 degrees from the body, palms down, feet shoulder-width apart, nothing in his hands. Plain light grey background, flat even studio lighting, no shadows, realistic stylized look.

**Sticky Fingers** (`grabber.glb`): same idea, "a sneaky burglar in a black-and-white striped shirt, black beanie and black eye mask". Keep the sack out of the picture; the game doesn't need it.

**Sam, Jack, Juice and Molly:** use a real full-body photo (see the end of this guide), or give the image tool their face photo and ask for "this person, full body, A-pose, plain grey background, wearing ...".

## Step 2: Generate the 3D model in Hunyuan3D

1. Sign in to Tencent Hunyuan 3D Global and choose **Image to 3D**.
2. Upload your reference picture.
3. Settings, if offered:
   - **Textures / PBR materials: on.**
   - **Face count (polygons): the lowest option** (about 40,000). More detail only makes the file too big for Mixamo and slower in the game.
4. Generate. It takes a few minutes. Spin the preview and check:
   - Are the arms separate from the body, with a gap under the armpits?
   - Are there two clear legs? (For Big Blue's dress, a skirt shape with feet showing is fine.)
   - Does the back look reasonable? It's invented, so it's often the weakest part.
5. Don't like it? Generate again (you get 20 a day) or fix the picture. Usually the fix is arms further out or a plainer background.
6. **Download as GLB.**

## Step 3: Clean it up in Blender

1. Open Blender. Delete the default cube, camera and light (select all with A, then X).
2. File > Import > **glTF 2.0**, and pick the GLB from Hunyuan.
3. **Delete anything that isn't the character.** Hunyuan sometimes adds a floor disc or a chunk of background. Click it and press X.
4. **Stand it up and face it forward.** Press numpad 1 (front view). The character should stand upright on the grid and face you. If not, rotate it (R, then X/Y/Z, then the degrees). Then Object > Apply > **All Transforms**.
5. **Check the size of the mesh.** Turn on Overlays > Statistics (top right of the viewport) to see the triangle count. If it's over about 50,000, add a **Decimate** modifier (wrench tab > Add Modifier > Generate > Decimate) and lower the Ratio until it reads 30,000–50,000, then apply it (Ctrl+A over the modifier). The texture stays on.
6. **Export for Mixamo:** File > Export > **FBX**. Set Path Mode to **Copy** and click the small **embed textures** box next to it so it turns blue. Under Include, tick **Selected Objects** (select the character first). Save as `bigblue_for_mixamo.fbx`.

Mixamo is happiest with files under about 30 MB. If yours is bigger, decimate more or shrink the texture (Image editor > Image > Resize to 2048 or 1024).

## Step 4: Skeleton and animations in Mixamo

1. Go to **mixamo.com**, sign in, and click **Upload Character**. Drop in the FBX.
2. Place the markers: **chin, wrists, elbows, knees, groin**. Leave Skeleton LOD on **Standard Skeleton (65)**. Click Next.
3. Check the preview animation. If the arms tear or the dress stretches badly, go back and adjust the markers. The groin marker is the one that matters most for Big Blue's dress.
4. **Pick the animations.** In the Animations tab, search for each one:

   | Who | idle | walk | run | attack | death | extras |
   | --- | --- | --- | --- | --- | --- | --- |
   | Cousins | "zombie idle" | **"zombie walk"** | "zombie running" | **"zombie attack"** | **"zombie dying"** | "zombie scream" as `hit` |
   | Big Blue | "angry" or "breathing idle" | a heavy, slow walk (try "walking", "sad walk", "old man walk") | "running" (her charge) | "punching" or "hook punch" | "dying" | "hit reaction" as `hit` |
   | Gary | "idle" | "drunk walk" if it's there, otherwise "walking" | "jogging" | "punching" | "dying" | "climbing" as `climb` |
   | Teammates | "idle" | "walking" | "running" | – | "dying" | "knocked out" or "lying" as `downed` |

5. **Tick "In Place"** on every walk and run before downloading. Without it the animation moves the character forward on its own, which fights the game.
6. **Download each one:**
   - The **first** animation: Format **FBX Binary**, Skin **With Skin**, 30 frames per second.
   - **Every other** animation: same, but Skin **Without Skin**.
   - Name the files as you go (`bb_walk.fbx`, `bb_attack.fbx` ...). It makes the next step easier.

## Step 5: Combine the animations in Blender

1. New Blender scene. Delete the cube, camera and light.
2. File > Import > **FBX**: import the **With Skin** file. That's your character.
3. Import each **Without Skin** FBX the same way. Each brings in an extra skeleton carrying one animation.
4. Open the **Dope Sheet** editor and switch its mode to **Action Editor**. Click your character's skeleton (the one with the body). The action dropdown lists every animation, each named like `Armature|mixamo.com|Layer0`. For each one:
   - pick it in the dropdown and play it (spacebar) to see which it is,
   - **rename it** to `idle`, `walk`, `run`, `attack`, `death`, `hit`, `climb` or `downed`,
   - click the **shield icon (Fake User)** so Blender keeps it.
5. Delete the extra skeletons from the Without Skin files (click them in the Outliner and press X). The renamed actions survive because of the shield.
6. Set the character's action back to `idle`.
7. **Textures missing?** (The body shows grey or pink.) Select the body, go to the Material tab, and point the Base Color image at the texture from the original Hunyuan GLB. Then File > External Data > **Pack Resources**.

## Step 6: Export the .glb

1. Select the skeleton and the body.
2. File > Export > **glTF 2.0** with:
   - Format: **glTF Binary (.glb)**
   - Include: **Selected Objects**
   - Transform: **+Y Up** on
   - Mesh: **Apply Modifiers** on
   - Animation: on, mode **Actions** (so every action is exported, not just the active one), **Always Sample Animations** on
   - Skinning: on
3. Save straight into the game's `assets/models/` folder as `goon.glb`, `bigblue.glb`, `gary.glb` and so on.

## Step 7: Test it

1. Run the game from a terminal so you can read its messages: `gradlew lwjgl3:run --args="--solo"`
2. Look for a line like:
   ```
   [art] model goon: height 1.71 -> 1.8, clips: idle, walk, run, attack, death,
   ```
   If your animation names aren't in that list, they didn't export. Check the shields (Step 5) and the **Actions** mode (Step 6).
3. Cousins appear in round 1, Gary in round 3, Big Blue in round 5. To see Big Blue right away, temporarily save her as `goon.glb`.

| Problem | Fix |
| --- | --- |
| Walks backwards or sideways | Add `bigblue.yaw=180` (or `90` / `-90`) to `assets/models/models.properties` |
| Too big or small | `bigblue.height=2.2` in the same file |
| Slides forward, then snaps back | That walk or run wasn't downloaded with **In Place**. Re-download it. |
| Stands still in a T-pose | The animation names don't match the table. Check the `[art] model ... clips:` line. |
| Mixamo says "trouble receiving your upload" | File too big. Decimate more (Step 3) or shrink the texture. Try once without textures to confirm, then put them back in Step 5. |
| Mixamo's preview tears the arms or dress | Re-place the markers. If it keeps happening, regenerate in Hunyuan with arms further from the body. |
| Pink, white or grey instead of the texture | Step 5, point 7. |
| "could not load model" in the log | Re-export as **glTF Binary**, all-lowercase file name, matching the table. |
| The game slows down with lots of cousins | The cousin model is too heavy. Decimate it to about 20,000 triangles. |

---

## Sam, Jack, Juice and Molly

**Already done:** your four photos are cropped and installed in `assets/faces/`. They show on the character cards, the HUD, the scoreboard, the cutscene and the cartoon bodies. Replace a file to change a face.

A 3D model of a teammate is optional. You never see your own body (it's first person), so it only shows when someone else (or a bot) plays that character. To make one, the steps above work the same. The input picture is the only difference:

- **Best:** take a **real full-body photo**, front-on, arms held out (the A-pose from Step 1), plain wall, even daylight, wearing the outfit you want in the game. Upload that to Hunyuan3D.
- **Or:** give the AI image generator the face photo and ask for "this exact person, full body, A-pose, plain grey background, wearing a blue hoodie" (or whatever they wear), then use that.

Likeness from one picture is decent from a distance and soft up close. That's fine here: you mostly see teammates across a room. For animations use idle, walking, running, dying and a "knocked out" clip named `downed`.

Put their real heights in `assets/models/models.properties`. These numbers are placeholders:
```
juice.height=1.93
sam.height=1.78
jack.height=1.80
molly.height=1.68
```

## Other ways to make a body

- **Mixamo's own characters.** Mixamo has a free roster of ready-rigged people. For Sticky Fingers or Sugar Rush you can pick one, recolor the clothes in Blender, and skip Steps 1–3.
- **MPFB 2 (free Blender plugin).** Builds a human from sliders (gender, weight, height, age) with clothes from free asset packs. It's more work than Hunyuan, but the bodies come out clean and rig well. Install it from Edit > Preferences > Get Extensions (search "MPFB"), build the character, then export FBX as in Step 3 and continue from Step 4.
- **KeenTools FaceBuilder** (paid, about $18 a month, free trial). Builds an accurate 3D head from several photos of a real person. It's the best likeness route for the four of you if the AI route isn't close enough.

## Changing the house

Furniture comes from Poly Haven (CC0). To swap a piece, change its ID in `tools/fetch_house_assets.py` and in the `buildProps()` list in `House.java`, then run `python tools/fetch_house_assets.py`. Packs from itch.io work too: drop a `.glb` into `assets/props/` (for example `assets/props/recliner.glb`) and use `recliner` as the name in `buildProps()`.
