# Number Merge — Gameplay Screen Implementation Plan

## Context

`D:\GameProjects\NumberMerge` is a bare Android Studio template: Jetpack Compose (BOM 2026.02.01), Kotlin 2.2.10, AGP 9.4.1, `minSdk 37`, package `com.techbro.numbermerge`. `MainActivity.kt` currently renders a "Hello Android" greeting. No game code, no game assets, no persistence layer exist.

Goal: build a **fully playable** mobile Merge Cell / 2048-style number game that visually matches `@designs/mergeapp.jpeg`, plus the supporting features that make it feel like a shipped product.

### Reference design reading (designs/mergeapp.jpeg, 320×568)

| Element | Observation |
|---|---|
| Background | Pure black `#000000` |
| Top-left HUD | Dark rounded pill, 💎 diamond icon + white bold `300`, green circular `+` badge overlapping the pill's right edge |
| Top-right HUD | Dark rounded pill, 👑 crown icon + white bold `2800` |
| Board | 5 cols × 6 rows, rounded-square tiles (~14% corner radius), flat saturated fills, white bold condensed numerals, no inner gradient |
| Connector lines | Bright green 3px bars drawn **between horizontally/vertically adjacent tiles of equal value** — this is the visual signature of the reference |
| Tile palette | `2`→green `#2ECC20`-ish, `4`→cyan `#0EA5E9`, `8`→purple `#9B45E8`, `32`/`256`→red `#E31B23`, `64`→orange `#F97316`, `128`→amber `#FBBF24`, `512`→magenta `#D9198B` |
| Bottom-left | Square dark "power/bomb" tile with a red `NEW` badge |
| Bottom bar | Row of 4 square dark icon buttons: megaphone, undo, gift, pause |
| Spacing | Generous black gutters between HUD, board, and bottom bar |

### Confirmed design decisions (from user)

1. **Mechanic**: classic 2048 **swipe-to-move** (not drag-into-adjacent-cell). Row/column slide, equal tiles merge.
2. **Board sizes**: 4×4 and 5×6 classic 2048 sizes, varying by level.
3. **Progression**: **target-value levels, no move limit**. Lose only when no legal move exists.
4. **Bottom bar**: **all buttons functional** — megaphone, undo, gift, pause (plus the bottom-left power tile).
5. **Persistence**: board, level, score, gems persisted across sessions.
6. **Scoring**: standard 2048 merge scoring **plus a combo multiplier** for chains within a single move, with combo banner + floating score text + particle burst.

---

## Target architecture

```
com.techbro.numbermerge
├── MainActivity.kt              (rewire to NumberMergeApp / GameScreen)
├── game/
│   ├── GameModels.kt            Tile, Cell, Direction, GameState, LevelConfig, ComboEvent
│   ├── GameLogic.kt             pure functions: slide/merge, spawn, target check, scoring
│   ├── GameViewModel.kt         state holder, coroutine-free reducer + animation sequencing
│   └── Persistence.kt           SharedPreferences (JSON via org.json) save/load
├── ui/
│   ├── GameScreen.kt            root scaffold, HUD, board, bottom bar, overlays
│   ├── GameBoard.kt             responsive grid + swipe gesture + tile rendering
│   ├── TileVisuals.kt           value→color/type ramp, connector-line renderer
│   ├── Hud.kt                   gems pill, crown/level pill, score/combo readout
│   ├── BottomBar.kt             4 icon buttons + power tile
│   ├── Overlays.kt              win / lose / pause dialogs, combo banner
│   └── theme/
│       ├── Color.kt             (rewrite: game palette)
│       ├── Type.kt              (rewrite: game typography)
│       └── Theme.kt             (rewrite: always-dark, no dynamic color)
└── ui/effects/                  FloatSpark particle system, HapticFeedback wrapper
```

**Dependency changes** (`app/build.gradle.kts`): add
- `implementation(libs.androidx.lifecycle.viewmodel.compose)` → `androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1` (add to `libs.versions.toml`)
- `implementation(libs.androidx.compose.animation)` → `androidx.compose.animation:animation` (BOM-managed, no version ref)
- `implementation(libs.androidx.compose.foundation)` → `androidx.compose.foundation:foundation` (BOM-managed — needed for `detectDragGestures`, `pointerInput`)
- `implementation(libs.androidx.datastore.preferences)` — **optional**, only if DataStore chosen; plan uses SharedPreferences to keep the dep tree small.

Keep `minSdk 37`; no new AndroidX versions beyond BOM.

---

## Implementation tasks (ordered)

### 1. Theme & design tokens
- **Color.kt**: replace placeholder purples with the game palette — `Background = #000000`, `SurfaceDark = #1A1A1A` (HUD pills / buttons), `TileText = #FFFFFF`, `ConnectorGreen = #22E05A`, `AccentGreen = #34C759`, `GemCyan = #38BDF8`, `CrownGold = #FBBF24`, `DangerRed = #FF3B30`.
  Tile ramp (value → fill) keyed off the reference: `2 #2ECC20`, `4 #0EA5E9`, `8 #9B45E8`, `16 #00C2A8`, `32 #E31B23`, `64 #F97316`, `128 #FBBF24`, `256 #EF4444`, `512 #D9198B`, `1024 #8B5CF6`, `2048 #F59E0B`. Beyond 2048 → `#FFFFFF` fill with dark text.
- **Type.kt**: define `TileNumberStyle` (ExtraBold, sizes auto-fit by digit count: 1–2 digits large, 3 digits medium, 4+ small), `HudValueStyle` (Bold), `LabelStyle`. Use `FontFamily.SansSerif` with `FontWeight.ExtraBold` to match the reference's heavy condensed look.
- **Theme.kt**: force `darkColorScheme` with the black background; **disable dynamic color** (`dynamicColor = false` default) so the palette always matches the reference. Set `MaterialTheme.colorScheme.background = Color.Black` and make `Scaffold` container color black.

### 2. Domain model & pure game logic (`GameModels.kt`, `GameLogic.kt`)
Keep logic **pure and unit-testable** — no Compose or Android imports.

- `enum class Direction { UP, DOWN, LEFT, RIGHT }`
- `data class Cell(val row: Int, val col: Int, val value: Int)`
- `data class GameState(...)`:
  - `grid: List<List<Int>>` (rows × cols, 0 = empty)
  - `size: BoardSize` (`FOUR_BY_FOUR`, `FIVE_BY_SIX`)
  - `score: Int`, `gems: Int`, `level: Int`
  - `movesMade: Int`
  - `phase: GamePhase` (`PLAYING`, `PAUSED`, `WON`, `LOST`)
  - `bestTile: Int` (highest tile on board)
  - `undoStack: List<UndoEntry>` (bounded to 20)
  - `pendingTarget: Int`
  - `comboEvent: ComboEvent?` (transient — consumed by the UI)
- `data class LevelConfig(val rows: Int, val cols: Int, val target: Int, val spawnValues: List<Int>)`

**Slide & merge algorithm** (`GameLogic.slide(grid, direction) -> MoveResult`):
- Standard 2048 compression: walk the grid in the direction's order, gather non-zero values into a list, then walk that list pairing equal adjacent values (`v, v` → `2v`, add `2v` to `baseScore`), leaving a lone trailing value unmerged. Rebuild the grid. **Critically, a tile produced by a merge must not merge again in the same move** — use the "scan-and-emit" formulation where merged results are emitted without being re-examined.
- Return `MoveResult(changed: Boolean, grid: List<List<Int>>, gainedScore: Int, mergedCells: List<Cell>, spawnedCell: Cell?, chainIndex: Int)`.

**Cascading chain merges**: the user asked for cascading chain merges. Under classic 2048 a single swipe produces at most one merge per tile, so "chains" here means **multiple merges across a single move**, ordered by distance travelled. Implement chain scoring as: the Nth distinct merge in one move scores `base * N` (so a 4-merge move yields 2v, 4v, 6v, 8v). Additionally implement **true cascade chains**: after a merge, if the resulting tile becomes orthogonally adjacent to another equal tile that did *not* move this turn, it merges again in a follow-up resolution wave. Model this as `GameLogic.resolveCascades(state) -> List<Wave>` returning successive merge waves; each wave increments `chainIndex`, which feeds the combo multiplier. Cap wave depth at 4 to keep turns snappy, and mark cascades with a distinct "chain" visual (gold ring pulse) vs. a normal merge.

**Spawn**: after a successful move, spawn one new tile (2 with 90% probability, 4 with 10%) in a random empty cell. If the board is full → check for any legal move (any adjacent equal pair) → if none, `phase = LOST`.

**Target / level progression**:
- `LevelConfig` table: level 1 → 4×4, target 64; level 2 → 4×4, target 128; level 3 → 5×6, target 256; level 4 → 5×6, target 512; level 5+ → 5×6, target `512 * 2^(level-5)` capped at 2048, then cycles upward with a "mastered" completion.
- Win condition: a tile reaches `target` → `phase = WON` → win overlay → "Next Level" button builds the next level's board (fresh grid seeded with the level's spawn values, carrying over score and gems).
- Lose condition: board full **and** no legal move → `phase = LOST` → lose overlay with Restart.
- Since there is no move limit, a **"no moves in N seconds"** guard is not needed; instead the lose overlay offers Restart.

**Scoring & combo**:
- Merge of value `v` into `2v` awards `2v` base points.
- Combo multiplier = `1 + chainIndex` where `chainIndex` is the number of merges already made **in this same swipe** (so the 1st merge is x1, 2nd is x2, 3rd x3).
- Combo reward bonus: at chain ≥ 3, also grant `+5` gems and a `+2` gem per extra chain.
- `ComboEvent(comboCount: Int, gained: Int, cell: Cell, value: Int)` emitted for the UI banner.

**Undo**: `UndoEntry` stores the previous `grid`, `score`, `gems`, `level`, `phase`. Undo pops the stack, restores, and is cleared on level advance. Undo is disabled (button greyed, no-op) when the stack is empty or the game is over.

**Hint (megaphone)** — the reference's megaphone maps to a *hint/boost*. Implement `GameLogic.findHint(grid) -> Pair<Cell, Cell>?` returning a swappable equal adjacent pair. Tapping the megaphone: highlights the pair with a pulsing green connector for 2.5s (and, if the player has ≥ 50 gems, offers an optional "Auto-Merge" spend that performs the hinted move; per the "all buttons functional" decision, the button shows the hint and its long-press spends gems to auto-merge). Keep the auto-merge behind a clear confirmation dialog so it is never a surprise spend.

**Gift** — opens a gift dialog offering a one-time-per-session **daily reward**: `+50 gems` for free (claim once per calendar day, persisted by date), and an optional **watch-ad placeholder** for `+100 gems` that, since no ad SDK is present, shows an explanatory dialog ("Ads coming soon — collect your free daily gift instead"). The gift must never be a dead button.

**Power/bomb tile (bottom-left, with `NEW` badge)** — implements the reference's "power" tile as a **Bomb**: spending 100 gems removes a random tile (or a user-selected tile) from the board and spawns a replacement, giving the player a way out of a nearly-stuck board. Implement as: tap the tile → enters "bomb targeting" mode (board dims, a crosshair cursor follows the finger) → tap a cell to destroy that tile. Cost 100 gems; button is disabled when gems < 100.

**Pause** — pauses input, shows a pause overlay with Resume, Restart, and a level/goal summary.

### 3. State management (`GameViewModel.kt`)
- `class GameViewModel(app: Application) : AndroidViewModel(app)`.
- Holds `MutableStateFlow<GameState>`; exposes `state: StateFlow<GameState>`.
- Public API: `swipe(direction)`, `undo()`, `pause()`, `resume()`, `restart()`, `nextLevel()`, `useHint()`, `claimGift()`, `selectBombTarget(row, col)`, `enterBombMode()`.
- **Animation sequencing**: merges should animate. Keep the board state and a separate `animationState` (list of `AnimatedTile` with `from`/`to` offsets, scale, and merge-pop phases) so the grid can animate while the logical state is already updated.
  - On `swipe`: compute `MoveResult`, set logical state immediately, set `animationState` = tiles with translated offsets (slide, 120ms, `FastOutSlowInEasing`), then after the slide, run merge phase (scale-punch + fade of absorbed tile, 160ms), then spawn phase (scale-in of the new tile, 140ms), then cascade waves. Use `kotlinx.coroutines.delay` inside `viewModelScope`; `BoardSize` change triggers a new board.
  - Keep a `busy` flag so input during animation is ignored (or queued) — prevents desync between visuals and logic.
- **Persistence**: on every state mutation (debounced ~300ms) write JSON to `SharedPreferences("number_merge_prefs")`:
  - `grid` (flattened int array), `rows`, `cols`, `score`, `gems`, `level`, `movesMade`, `phase`, `bestTile`, `undoStack` (serialized list), `lastGiftDate`, `totalMerges`.
  - Load on init; if absent, start a fresh level 1 board. Validate loaded data (correct dimensions, level valid) and fall back to a fresh board on any parse error.
- `totalMerges` and `bestScore` persisted for a stats row in the HUD / pause overlay.

### 4. UI — HUD (`Hud.kt`)
Match the reference exactly:
- **Left pill**: `Surface` with `Color(0xFF1A1A1A)`, `RoundedCornerShape(24.dp)`, padding, containing a 💎-styled icon (custom `Canvas`/`ImageVector` diamond in `GemCyan`), the gem count in white ExtraBold, and a **green circular `+` badge** (`AccentGreen`, white `+`) overlapping the pill's trailing edge. Tapping `+` opens the gift dialog.
- **Right pill**: `Surface` dark rounded pill with a 👑-styled crown icon in `CrownGold` and the **level number** in white ExtraBold. The reference shows `2800`; here the right pill shows the current **level** (and tapping it opens a level/score info sheet). If the score is more valuable to show, render `Level · Score`. **Decision: right pill = level number with crown; score displayed in a centered HUD row beneath the pills** — the reference has no visible score, but the game requires one, so a slim score/combo readout sits under the board or between HUD and board in a subtle white ExtraBold.
- Score readout: centered, white ExtraBold, `Score 12,480`; when a combo fires, it animates to a gold accent and shows `COMBO x3!` beneath it.
- Use `AnimatedContent` for the score so it rolls/animates on change; add a subtle scale-punch on the gem counter when gems increase.

### 5. UI — Board (`GameBoard.kt`, `TileVisuals.kt`)
- **Responsive grid**: use `BoxWithConstraints` + `LazyVerticalGrid`/`Column`-of-`Row`? — prefer a custom `Layout` or `Column { repeat(rows) { Row { repeat(cols) { ... } } } }` inside a `BoxWithConstraints` so cell size = `min(maxWidth/cols, maxHeight/rows)` with a fixed gap. Compute `cellSize` from available space, subtract `gap` and `padding` so the board always fits without scrolling, in portrait and landscape, and on small devices (min cell ≈ 44dp for touch).
- **Swipe gesture**: `Modifier.pointerInput` with `detectDragGestures` (or `awaitEachGesture` + `awaitHorizontalTouchSlopOrCancellation` for clean 4-way detection). Threshold ≈ `24.dp` in pixels. Determine the dominant axis from the drag delta; fire `onSwipe(direction)` once per gesture (`awaitDrag` ends → reset). **Also support keyboard/D-pad and on-screen swipe affordances for accessibility**, and add `Modifier.semantics { }` with custom actions for accessibility (move Up/Down/Left/Right).
- **Tile rendering**:
  - Rounded square, `RoundedCornerShape(cellSize * 0.18f)` to match the reference's soft corners.
  - Flat fill from the value ramp; optional very subtle vertical gradient (2% lightness) — the reference is flat, so keep it **flat** with a slight darker border/shadow for depth.
  - Number centered, white, ExtraBold, auto-sized by digit count.
  - New/spawned tile: quick scale-in from 0.6 + fade.
  - Merged tile: scale-punch to 1.18 then settle to 1.0, plus a white radial flash overlay.
- **Connector lines (signature visual)**: for every pair of **orthogonally adjacent tiles with equal value**, draw a bright green bar in the gap between them (2.5–3dp thick, `ConnectorGreen`, slight glow). This matches the reference's green connectors. Draw these **behind** the tiles in the board `Canvas`, computed from the same layout offsets the tiles use.
  - Only render connectors for values ≥ 2 and skip the pair if either tile is mid-animation.
- **Empty cell style**: the reference board has no visible empty cells (fully packed). With 2048 mechanics there will be gaps after moves — render empty cells as very dark `#101010` rounded squares (or fully transparent). **Decision: render a subtle `#141414` rounded square** so the grid structure stays visible, matching the reference's packed look.
- **Particle effect**: on a merge, emit 8–12 small white/gold sparks from the merged cell's center that expand and fade over ~450ms. Implement a lightweight custom `Canvas` overlay with an `Animatable`-driven list of particles (no particle library needed).
- **Invalid move feedback**: when a swipe changes nothing, shake the board horizontally (±6dp, 3 oscillations, 220ms) and flash a short "No moves!" toast. Also use `HapticFeedbackConstants` (light on valid move, reject on invalid).

### 6. UI — Bottom bar (`BottomBar.kt`)
Match the reference: a centered row of 4 square (~44–52dp) dark (`#1A1A1A`) rounded buttons with rounded-square icon glyphs, plus the separate square power tile at bottom-left with the red `NEW` badge.
- Icons drawn as Compose `ImageVector`s / `Canvas` (no image assets needed): megaphone (hint/boost), undo (curved arrow), gift (box with ribbon), pause (two bars). Crown and diamond from the HUD likewise.
- Each button: rounded 12dp, `background = #1A1A1A`, subtle `#2A2A2A` border, white/amber icon.
  - **Megaphone** → hint (pulses the connector of a valid pair) / long-press → spend 50 gems to auto-merge that pair.
  - **Undo** → undo last move; greyed out when no history.
  - **Gift** → daily gift dialog (+50 gems, or +100 via the placeholder ad path).
  - **Pause** → pause overlay.
- **Power/bomb tile (bottom-left)**: dark square with a crossed-tools / bomb glyph and a red `NEW` badge in its top-right corner. Tapping arms bomb mode (cost 100 gems, disabled if gems < 100). The badge hides once the player has used the bomb once.
- Bonus (bottom-right area, per reference there's a spare pause-like button): reference shows a separate larger pause button at far right — implement as the **menu/settings** button opening a sheet with sound toggle, haptics toggle, and "How to play". *(Optional polish; implement if time permits.)*

### 7. UI — Overlays (`Overlays.kt`)
- **Win overlay**: dark scrim, gold-bordered card, "Level Complete!", target shown, score, gems earned, buttons **Next Level** (primary, green) and **Menu**.
- **Lose overlay**: dark scrim, red-accented card, "No Moves Left!", final score, best score, buttons **Restart** (primary) and **Menu**.
- **Pause overlay**: card with Resume / Restart / How to play, plus stats (level, score, best, total merges, gems).
- **Gift dialog**: "+50 Gems" claim button, shows today's status; the ad variant shows an explanatory message.
- **How to play sheet**: swiping slides tiles, equal tiles merge, reach the target to clear the level.
- Animations: `AnimatedVisibility` with `scaleIn`/`fadeIn` for cards, `spring` damping for buttons.

### 8. Visual polish & feel
- Screen: pure black background; HUD row pinned top with `WindowInsets` padding (edge-to-edge is enabled in `MainActivity`).
- Add a very subtle radial vignette / soft glow behind the board for depth (a `Canvas` with a radial gradient at ~4% opacity) — optional, low risk.
- Animations summary (durations): slide 120ms `FastOutSlowIn`, merge punch 160ms `spring(damping=0.4)`, spawn 140ms `EaseOutBack`, combo banner 700ms pop + fade, score roll 300ms, invalid shake 220ms, particles 450ms.
- Respect `Settings.Global.ANIMATOR_DURATION_SCALE` / reduced motion by shortening durations when the system animation scale is 0.
- Sound/haptics: use `HapticFeedback` for merges/combos; optional `ToneGenerator`/`SoundPool` click is out of scope unless trivial — keep haptics only.

### 9. Wiring & entry point
- `MainActivity.kt`: replace the greeting with `NumberMergeTheme { GameScreen(viewModel = viewModel()) }`; keep `enableEdgeToEdge()`.
- `Theme.kt`: default `darkTheme = true`, `dynamicColor = false`.
- `themes.xml`: keep `Theme.NumberMerge` but set `android:windowBackground` to black so there is no white flash on launch; set `android:statusBarColor`/`navigationBarColor` to black and `windowLightStatusBar=false`.
- Add `android:configChanges` — not needed; Compose handles rotation, but **lock the board to portrait** if the responsive grid struggles: **Decision: support both orientations** via the constraint-based cell sizing; the board adapts because cell size is derived from available space.

### 10. Tests
Unit tests in `app/src/test/java/com/techbro/numbermerge/`:
- `GameLogicTest.kt`:
  - slide LEFT merges two adjacent equals into one double and reports `gainedScore`;
  - a merged tile does **not** merge again in the same move (`[2,2,2,2]` → `[4,4,0,0]`);
  - `[2,2,2]` → `[4,2,0]` (no triple merge);
  - DOWN / UP / RIGHT symmetry;
  - no-op swipe returns `changed = false`;
  - cascade chain detection: a merge that leaves the result adjacent to an equal stationary tile produces a second wave;
  - combo multiplier scales score by chain index;
  - lose detection: full board with no adjacent equal pair → `LOST`; full board with a pair → not lost;
  - target reached → `WON`;
  - undo restores prior grid/score and empties the stack when empty;
  - level config progression returns the expected next target/size.
- `PersistenceTest.kt` (uses a temp `SharedPreferences` via Robolectric-free approach — keep it as a pure JSON codec test): `GameStateCodec.encode/decode` round-trips grid, score, gems, level, undo stack; corrupt input returns `null` rather than throwing.

---

## Validation

1. `./gradlew :app:assembleDebug` — must compile with no errors/warnings of substance.
2. `./gradlew :app:testDebugUnitTest` — all GameLogic/persistence unit tests pass.
3. `./gradlew :app:lintDebug` — no new lint errors.
4. Manual run on an emulator/device:
   - Swipe left/right/up/down → tiles slide and merge; screen shakes and toasts on an invalid swipe.
   - Chain merges across one swipe increment the combo banner and multiplier.
   - Reaching the target shows the win overlay; Next Level rebuilds the board at the next size/target.
   - Filling the board with no adjacent equals shows the lose overlay.
   - Undo restores the previous board; Undo greys out with an empty stack.
   - Force-stop and relaunch → board, score, level, and gems are restored.
   - Bomb tile: with ≥100 gems, arm → tap a cell → tile is replaced; button disabled under 100 gems.
   - Gift: claim once per day, second claim shows "already claimed".
   - Megaphone: highlights a valid pair; long-press spends gems to auto-merge.
   - Portrait and landscape both fit the board with no clipping; board readable on a 5" and a 6.7" device.

## Risks / mitigations

- **Animation vs. logic desync**: guard all input with a `busy` flag during the animation sequence; the logical state is the single source of truth and animations are a pure projection of it.
- **Cascade rule ambiguity**: true cascades (a merge result merging again into a *stationary* equal tile) is not standard 2048. Mitigation: implement it, cap it at 4 waves, and give it a distinct gold-ring visual so it reads as a bonus rather than a bug. If it proves confusing, it can be disabled with a single flag in `GameLogic`.
- **Persistence schema drift**: version the saved payload (`payloadVersion = 1`) and fall back to a fresh board on mismatch/parse failure.
- **No ad SDK**: the megaphone/gift "ad" path shows an explanatory dialog rather than a dead button.
- **Asset-free icons**: all HUD/bar icons are drawn with Compose `ImageVector`/`Canvas` so no PNG assets or icon fonts are needed.

## Out of scope

- Real ad SDK integration (placeholder dialog only).
- Online leaderboards / accounts / cloud sync.
- Sound effects beyond haptics.
- In-app purchases.

---

## Implementation record (completed)

The implementation follows the plan above. Files created under
`app/src/main/java/com/techbro/numbermerge/`:

```
├── MainActivity.kt            -> NumberMergeTheme { GameScreen() }
├── game/
│   ├── GameModels.kt          Direction, Cell, BoardSize, GamePhase, LevelConfig,
│   │                          ComboEvent, UndoEntry, GameState, MoveResult
│   ├── GameLogic.kt           pure slide/merge, cascades, scoring, level table, hints
│   ├── GameStateCodec.kt      versioned JSON encode/decode (defensive: null on bad input)
│   ├── GameStorage.kt         SharedPreferences wrapper + daily-gift date key
│   └── GameViewModel.kt       state holder, animation sequencing, busy guard, persistence
└── ui/
    ├── GameScreen.kt          root scaffold, HUD, board, bottom bar, overlays
    ├── GameBoard.kt           responsive grid, swipe gesture, connectors, particles
    ├── TileVisuals.kt         value -> colour ramp
    ├── GameIcons.kt           asset-free ImageVector icon set
    ├── Hud.kt                 gems pill, crown/level pill, score/combo readout
    ├── BottomBar.kt           4 icon buttons + power (bomb) tile
    └── Overlays.kt            win / lose / pause / gift / auto-merge / how-to-play
```

### Dependency changes actually applied

- `libs.androidx.lifecycle.viewmodel.compose` → `androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1`
- `libs.androidx.lifecycle.runtime.compose` → `androidx.lifecycle:lifecycle-runtime-compose:2.11.1`
- `libs.androidx.compose.foundation` → BOM-managed, no version ref
- `libs.androidx.compose.animation` → BOM-managed, no version ref
- `libs.json` → `org.json:json:20250107` (test only; the Android stubs throw in unit tests)

### Decisions taken where the plan left room

| Area | Decision |
|---|---|
| Combo multiplier | `1 + chainIndex` where `chainIndex` counts merges already made in the swipe (0-based). The Nth merge scores `base * N`. |
| Chain gem bonus | From the 3rd merge of a swipe: `+5`, then `+2` per extra merge. |
| Level targets | `64, 128, 256, 512` then `512 * 2^(level - 5)`, capped at 2048 (level 5 → 512, level 7+ → 2048). |
| Cascade rule | Only the *absorbed* tile is excluded from the next wave, so a merge result may merge again with a stationary equal neighbour. Capped at 4 waves; toggle with `GameLogic.CASCADES_ENABLED`. |
| Right HUD pill | Crown + current level. Score sits in a centred readout under the HUD. |
| Lose condition | Board full **and** no legal move (`GameLogic.evaluateOutcome`). |
| Restart / Next Level | Both rebuild the board but carry score, gems and stats over. |
| Rules sheet | Opens on top of the current overlay and restores it on close. Dismissing a paused game resumes play. |
| Bomb | Arms targeting mode: the board dims, a crosshair marks every tile, tapping one destroys it for 100 gems and spawns a replacement. The `NEW` badge hides after the first use. |
| Wide screens | The game column is capped at 520.dp so landscape does not stretch the bottom bar. |

### Bugs found and fixed during device verification

1. **Lose overlay fired on a nearly empty board** — the check only looked for "no legal move" instead of "board full *and* no legal move".
2. **A pure merge reported no change** — `changed` was only set when a tile moved, so merging two tiles that were already in place was treated as a no-op.
3. **Tiles rendered on top of each other** — tiles were laid out at the board centre and offset from there. They are now positioned absolutely from the top-left corner using the shared cell geometry.
4. **Dismissing the rules sheet left the game paused** — the board became unresponsive with no visible overlay. `dismissDialog()` now resumes, and the sheet restores the overlay it was opened from.
5. **A restored game could come back paused** — the persisted `PAUSED` phase is normalised to `PLAYING` on load.
6. **Combo banner overlapped the score readout** — the banner is now centred over the board.
7. **`NEW` badge was clipped** — the badge now lives in an unclipped wrapper.
8. **Tile numerals were fixed-size** — the font now scales with the cell size so it is proportional on every density.

### Verification performed

- `./gradlew :app:assembleDebug` — succeeds, no Kotlin warnings.
- `./gradlew :app:testDebugUnitTest` — 43 unit tests pass (`GameLogicTest`, `GameStateCodecTest`).
- `./gradlew :app:lintDebug` — no issues reported.
- Manual runs on a Pixel 10 Pro XL emulator:
  - Swipe in all four directions; tiles slide, merge and spawn; invalid swipes are rejected.
  - Merges score correctly, the combo banner fires (`COMBO x4!`) and grants the gem bonus.
  - Green adjacency connectors appear between every pair of equal adjacent tiles.
  - Target reached → "Level Complete!" overlay; Next Level starts level 2 with a fresh board.
  - Undo restores the previous board and the button greys out with an empty stack.
  - Hint highlights a valid pair with a pulsing gold ring; long-press opens the
    "spend 50 gems" confirmation and performs the merge.
  - Daily gift grants +50 gems once; the second attempt reports "already claimed".
  - Pause overlay shows level / target / score / best / merges / gems; How to play opens.
  - Bomb arms, dims the board, destroys the tapped tile for 100 gems and spawns a replacement.
  - Level 3 renders the 5x6 board and matches `designs/mergeapp.jpeg`.
  - Portrait and landscape both fit the board without clipping.
  - Force-stop and relaunch restores board, score, level, gems and the undo stack.

