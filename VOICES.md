# Voice lines

The intro cutscene plays a voice line when it finds a matching file in `assets/voice/`. If the file isn't there, the line plays silently with just the subtitle, the same as now. You can add them one at a time.

**File names:** exactly the ID in the table, lowercase, ending in `.ogg`, `.wav` or `.mp3`. For example: `assets/voice/bigblue_01.mp3`.

## The script

### Big Blue and Gary

| File | Who | Line | How to say it |
| --- | --- | --- | --- |
| `bigblue_01` | Big Blue | "WHERE'S. THE. BREAD." | Screaming, one word at a time, gravelly. She just blew a door off its hinges. |
| `gary_01` | Gary | "Don't you worry, baby. I'll get you that bread." | Slow, proud, a little drunk. He thinks this is romantic. |
| `gary_02` | Gary | "Baby? ...I'm stuck." | Strained and embarrassed. He's wedged in a window at the belly. |

### The four of you

| File | Who | Line | How to say it |
| --- | --- | --- | --- |
| `juice_01` | Juice | "Not the candy." | Horrified, clutching the bowl. |
| `molly_01` | Molly | "Batter up." | Cold and calm. She's holding a loaf like a baseball bat. |
| `jack_01` | Jack | "...So that was Big Blue." | Deadpan, after a long pause. |
| `sam_01` | Sam | "Welp." | Resigned. One word. |
| `molly_02` | Molly | "If anyone touches the bread, I'm not reviving them." | Dead serious. She means it. |
| `juice_02` | Juice | "Everybody hydrate. It's gonna be a long night." | Team-leader voice, P.A. energy. This is the last line before the title. |

### Narrator (optional)

The captions read like movie-trailer narration. Record them in a deep "In a world..." voice, or skip them and the captions stay silent.

| File | Line |
| --- | --- |
| `narrator_01` | "Thanksgiving night. Juice's house." |
| `narrator_02` | "Juice owns the finest candy, fresh herbs, and a loaf of Molly's legendary bread." |
| `narrator_03` | "He has never eaten dessert. Not once. He just... keeps it." |
| `narrator_04` | "Out past the county line, in a double-wide lit only by a blue bug zapper..." |
| `narrator_05` | "Big Blue. Sunday dress. Curlers in. She was not invited to Thanksgiving." |
| `narrator_06` | "Gary called every cousin he has. Then their cousins." |
| `narrator_07` | "11:48 PM. Juice is counting the candy. Again." |
| `narrator_08` | "Gary got stuck in the window. The cousins did not." |

## Recording the four of you

Your phone's voice recorder is fine.

1. **Quiet room.** A closet or a room with a bed and curtains is better than a kitchen; soft stuff stops the echo.
2. **Phone about a foot from your mouth**, a little to the side so the P's and B's don't pop.
3. **Three takes of each line**, then keep the best one. Say the file name before each take ("juice zero two, take one") so you can find it later.
4. **Trim the silence** at the start and end. The game plays the file at the exact moment, so dead air makes the line late.
5. **Convert to mp3, wav or ogg.** iPhones save `.m4a`, which the game can't play. Audacity (free) opens it: trim, then File > Export > MP3. Any online "m4a to mp3" converter works too.

The huddle lines are timed with these gaps: Jack at 0.4 s, Sam at 2.4 s, Molly at 3.7 s, Juice at 6.3 s. Keep Jack's and Sam's lines under 2 seconds and Molly's under about 2.5. If a take runs long, tell me how long it is and I'll move the timings.

## Big Blue and Gary: who voices them?

**Option 1: friends or family.** The funniest version. Anyone can do a big angry Southern lady or a drunk husband for three lines. Same recording steps as above.

**Option 2: AI voices with ElevenLabs Voice Design.** Describe the voice in words and it makes a new one; no real person's voice is copied. The free plan has 10,000 credits a month and includes Voice Design with three custom voice slots. All the Big Blue and Gary lines are about 120 characters, so the free plan covers them many times over. Free-plan audio can't be used commercially, which only matters if you ever sell the game.

Descriptions to paste into Voice Design:
- **Big Blue:** "A loud, raspy Southern woman in her 50s, heavy smoker's gravel, booming and furious, rural Kentucky accent."
- **Gary:** "A heavyset rural Southern man in his 50s, slow lazy drawl, slightly slurred, deep and good-natured."
- **Narrator:** "A deep, dramatic movie-trailer narrator, slow and serious."

Then paste each line, generate, download as mp3, and rename it to the file name in the table.

**Cloning a real person's voice** needs the paid Starter plan, plus that person's OK. The four of you recording yourselves is easier and sounds more like you anyway.
