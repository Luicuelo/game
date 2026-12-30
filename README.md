# Game

A minimal base for simple 2D games in JavaFX, in the style of the classic arcade machines: a world of
cells, with walls or with its edges joined, painted onto a canvas; sprites drawn as text, which turn,
move and collide; and sound effects from audio files or synthesized on the fly.

It is meant to be copied: each game takes its own copy and replaces the example.

The example is the smallest that uses every part: a ship flies and fires at some targets, which explode
and appear somewhere else. The ship follows the mouse, `W` or the up arrow thrusts, and a mouse button or
the space bar fires a bullet that follows the mouse too, but turns very little. With the `Keyboard` switch on, `A` and `D`, or the left and right arrows, turn the
ship instead of the mouse. `Start` goes full screen and `Pause` leaves it, `Iteration` advances a single
tick and `Reset` starts again; `Enter` presses `Start` and `Esc` presses `Reset`.

There is no build tool: the project is compiled with plain `javac` and run with
`java`, pointing `--module-path` at a local JavaFX SDK.

## How it works

All painting happens inside `CellGrid`; nothing is drawn on the canvas directly.

1. `CellGrid` owns a background layer of palette indices (0–255) and a
   picture with one colour per cell. Its `Wrap` says which edges are joined, so that anything
   stamped over one of them appears on the opposite side: `NONE`, four walls, as in the example; `EW`, right with
   left; or `ALL`, also top with bottom.
2. Each picture is built in layers: `Simulation.paint()` calls `Entities.paint()`,
   which goes through the entities in the order of its enum `Layer`, and
   each `Entity.paint()` stamps its sprites (`stamp`) into the grid's stamped
   layer; `CellGrid.paint()` then mixes that layer over the background into the
   picture, and `Simulation.paintImages()` stamps the images over it by alpha.
3. `WorldRenderer` copies the picture to a `WritableImage` of one pixel per cell
   and draws it on the `Canvas`, magnified without smoothing: it is the only one that knows of pixels. `Game` owns it and the
   `Simulation`, and neither knows the other: on each pulse it calls
   `simulation.paint()` and then `renderer.show(cells)`.
4. `Simulation` is the replaceable part: `step()` advances the simulation, and
   `FrameTimer` keeps it at 60 ticks per second regardless of the screen
   refresh rate (0, 1 or several ticks per pulse, capped at four).

## The pieces

| Class | What it does |
|-------|--------------|
| `Game` | JavaFX application: window, toolbar, animation loop; it makes the world and keeps the keyboard and the mouse up to date for the rules; in keyboard mode it moves the mouse with the keys |
| `Keyboard` | The keys held down right now; the shell translates the toolkit's keys into its own |
| `Mouse` | The cell where the mouse is and whether a button is held down |
| `WorldRenderer` | Shows the picture of a `CellGrid` on the canvas, each cell as a square block |
| `Shapes` | Points, lines, rectangles and circles over the background of a `CellGrid`; the example does not use them |
| `CellGrid` | Background and stamped layers, the picture they make, sprite and image stamps, and which edges are joined (`Wrap`) |
| `Simulation` | The rules of the game, replaceable: `step()`, `paint()` |
| `Entity` | An entity of the world: an anchor, a direction, a speed and some pieces, each one a sprite with its relative position, the ticks of each frame and whether it is seen; a state machine of its own (`setState()` changes the state, and `enter()` and `exit()` say what happens on entering it and on leaving it); `step()` moves it when it is its turn, `paint()` paints it and `onCollision()` and `onNear()` tell it what to do when it touches others or has them near |
| `EntityPilot` | Takes an entity to what it wants: it keeps the heading and the speed to reach, and brings the real ones closer, the heading at each turn and the speed at each move. It moves the entity only in the eight main directions, in the sixteen, or at any angle |
| `Entities` | The factory of the entities of the example: `ship()` makes the ship with its bullets and `targets()` the targets, at the scale `SCALE`. It keeps what it makes in layers, and `paint()` paints them in the order of the enum `Layer` |
| `Entities.Ship`, `Entities.Bullet`, `Entities.Target` | The entities of the example: each one extends `Entity` with its pieces, named in an enum, its states, and what only it can do: thrust, fire, explode... |
| `Sprite` | A picture of one or more frames (stills of its animation), stored as bitmaps: one per frame and direction, and a colour per frame. It never changes, so several entities can share it |
| `Drawings` | The game's pictures as text: `#` is the contour and the other marks are fills with their intensity (`*` 75%, `X` 50%, `x` 25%, `.` 15%) |
| `SpriteBuilder` | Turns the drawings into sprites; see [How a sprite is turned](#how-a-sprite-is-turned) |
| `Palette` | Named colours as packed RGB, shared by the rules and the picture, no JavaFX dependency |
| `Direction` | The sixteen directions, with turns and opposites |
| `Images` | Loads images from the classpath; a missing file answers `null`, never throws. Also mirrors, quarter-turn rotations and region copies, as plain pixel loops. Its `CellImage` holds one and stamps it on the grid, one pixel per cell |
| `Sound` | The audio contract the rules see: clips, notes, `SILENT` |
| `Sound.Instrument` | How a sound is: one of the four waves of the SID and its envelope (attack, decay, sustain, release) |
| `Sound.Note` | The twelve notes and their frequency in each octave: `Note.A.hz(4)` is 440 Hz |
| `Sound.Tune` | Notes for one instrument, played one at each call, over and over: a march, a melody |
| `Synthesizer` | Plays instruments on an emulated SID, the sound chip of the Commodore 64, with three voices at the same time |
| `GameSound` | Implements `Sound`: plays the audio files from `/game/sounds/` through JavaFX, and leaves the instruments to `Synthesizer` |
| `resid` (package) | reSID, the emulator of the SID; see [Credits](#credits) |

## How a sprite is turned

A drawing has few cells, so turning it cell by cell would look rough.
`SpriteBuilder` turns it on a finer canvas and then comes back to cells:

1. **Rotate.** The canvas has 4 × 4 points per cell. For every point, the turn is
   undone to find which cell of the drawing was there, and the point takes its
   intensity. Going backwards, from the result to the drawing, leaves no gaps:
   every point asks, so every point gets an answer.
2. **Shrink.** The 16 points of each cell vote its intensity. If most of them are
   empty, the cell is background, with a faint trace that softens the edge.
   Otherwise the most voted intensity wins, and the points of the contour count
   twice so that the outline stays closed.
3. **Magnify.** Each cell is repeated `scale` times across and down.

Bitmaps are built once, when the sprite is created; painting only copies them.

## Requirements

- JDK 17 or newer (`javac` and `java` must be 17+; check with `java -version`)
- JavaFX SDK 21.0.8, from <https://openjfx.io> — only its `lib` folder is needed
- No Maven, Gradle or other build tool

The examples use `path\to\javafx-sdk-21.0.8\lib` (Windows) and
`/path/to/javafx-sdk-21.0.8/lib` (Linux) as placeholders: replace them with the
`lib` folder of your own JavaFX SDK installation. Keep the quotes around the path
if it contains spaces.

If `javac -version` reports an older release, prepend your JDK 17+ `bin` folder to
`PATH` (`$env:JAVA_HOME` on Windows, `$JAVA_HOME` on Linux) or call the compiler by
its full path.

## Compile

Windows (PowerShell):

```powershell
javac -d build --module-path "path\to\javafx-sdk-21.0.8\lib" --add-modules javafx.controls,javafx.graphics,javafx.media src\game\*.java src\resid\*.java
Copy-Item -Recurse src\game\sounds build\game\sounds
Copy-Item src\game\game.css build\game
```

Linux (bash):

```bash
javac -d build --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls,javafx.graphics,javafx.media src/game/*.java src/resid/*.java
cp -r src/game/sounds build/game/
cp src/game/game.css build/game/
```

The classes are written to `build/`. `javac` does not copy resources, so the
`sounds` folder and `game.css`, the look of the toolbar, are copied next to the
classes: the game reads them from the classpath. Put your own images in `src/game/images/` and copy that folder
the same way.

## Run

Windows (PowerShell):

```powershell
java --module-path "path\to\javafx-sdk-21.0.8\lib" --add-modules javafx.controls,javafx.graphics,javafx.media -cp build game.Game
```

Linux (bash):

```bash
java --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls,javafx.graphics,javafx.media -cp build game.Game
```

Named parameters are appended after the main class:

| Parameter     | Default | Meaning                    |
|---------------|---------|----------------------------|
| `--width`     | 1200    | canvas width in pixels     |
| `--height`    | 900     | canvas height in pixels    |
| `--cell-size` | 3       | size of one cell in pixels |

```bash
java --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls,javafx.graphics,javafx.media -cp build game.Game --width=1024 --height=768 --cell-size=4
```

Frames that would need more than 128 MB of pixels fall back to the default
1200 × 900 canvas, and invalid values fall back to their defaults with a message on
standard error. A width or height that is not a multiple of the cell size is cut
down to the closest multiple below it; a width or height below 3 pixels is invalid.

## Project layout

```
src/
    game/
        Game.java          JavaFX application: window, toolbar, animation loop
        Keyboard.java      keys held down right now
        Mouse.java         where the mouse is, and its button
        WorldRenderer.java shows the picture on the canvas, magnified
        Shapes.java        lines, rectangles and circles over the background
        CellGrid.java      background, stamps, picture, joined edges
        Simulation.java    the rules, replaceable (a ship that fires at targets)
        Entity.java        an entity: sprites, position, heading, speed, states, collisions
        EntityPilot.java   takes an entity, little by little, to the heading and speed it wants
        Entities.java      the entities of the example: the ship, its bullets and the targets
        Sprite.java        frames, bitmaps per direction, colour per frame
        Drawings.java      the game's pictures, drawn as text
        SpriteBuilder.java turns the drawings into sprites
        Palette.java       named colours, no JavaFX dependency
        Direction.java     the sixteen directions
        Images.java        image loading, mirrors, rotations, region copies
        Sound.java         the audio contract, with its instruments, notes and tunes
        Synthesizer.java   plays the instruments on the SID
        GameSound.java     audio files through JavaFX, the rest to Synthesizer
        game.css           look of the toolbar
        sounds/            audio files (.wav)
    resid/                 emulator of the SID chip, unchanged
build/                     compiled classes and resources (generated, not versioned)
```

## Building your own game

- Copy the project and give it the name of your game: the folder and the `package` of `src/game`, the path
  of the sounds in `GameSound`, the title of the window in `Game` and the main class to run.
- Replace `Simulation`: `step(iterations)` advances the simulation,
  `paint()` paints what the world should show into the grid. The animation loop
  of `Game` calls them. The keyboard mode also asks it for `shipDirection()` and `farCell()`, to move the
  mouse with the keys: a game without a ship can take that mode out of `Game`.
- Draw pictures as text in `Drawings` and add a method to `SpriteBuilder` that
  returns them ready to stamp, as `hull(scale)` and `target(scale)` do:
  call `spriteOf` with one drawing and one colour per frame, and the number of
  directions: 16, 8, 4, or 1 for a picture that never turns.
- Write a class that extends `Entity`, in `Entities`, for each visible thing, and a
  method of `Entities` that makes it and puts it in its `Layer`, which says what it is painted over: how often and how
  much it moves, `ticksPerMove` and `cellsPerMove`, how often and how much it
  turns, `ticksPerTurn` (1 unless given) and `degreesPerTurn` (22.5 unless given). `addPiece(name, sprite, x, y, frameTicks)` gives it each
  of its sprites, at a position relative to its anchor, with the ticks that each frame
  is seen, and the name, a value of an
  enum of its own, is how the other methods call that piece. The rules say
  what the entity wants to its `pilot`: `aimAt()` to go to a cell and `setTargetTicksPerMove()`
  for its speed. An entity moves only in the eight main directions unless its pilot is told
  `allowSixteenDirections()`, as the ship, or `allowAnyAngle()`, as its bullets. Call `step()` on every tick: the entity turns, moves
  and changes speed when it is time for it, and answers whether it moved.
  The faster it goes, the further ahead of its anchor it is painted. `place()` sets
  its position at once, `face()` its direction and `showOnly()` its visible pieces.
  Each entity has an enum of states, each lasting so many ticks, 0 for ever, and
  `nextState()` is the one it goes into when a state lasts out. `setState()`
  changes the state, and `enter()` and `exit()` say what the entity does on entering a
  state and on leaving it, as the explosion of a target does; what
  it does on each tick goes in its `step()`. `onCollision(entities, action)` makes
  it look, at the end of every step, whether it touches any entity of a list, and do
  something with it: rectangles first, then cell by cell. `onNear(entities, distance, action)` does
  the same with those that are close, and `Entity.onCollision(ones, others, action)` sets one rule for a whole list. `setSolid()` leaves a
  piece out, such as a flame. The animations start with the
  state: one that lasts as long as its frames, like an explosion, shows them once. `Entity.paint()` stamps
  every shown piece in the bitmap of its direction, its relative position
  turned with the entity.
- Choose which edges of the world are joined where `Game` makes the `CellGrid`: `Wrap.NONE`, `EW` or `ALL`.
- Load PNGs with `Images.load`, wrap them in `Images.CellImage` and stamp them with
  its `stamp`, inside `Simulation.paintImages()`; derive variants with its other methods (mirrors, rotations, region copies).
- Play sounds from the rules through the `Sound` field: `play("file.wav")` for an
  audio file, `play(instrument, hz, ms)` for a note, with `Note` to name it,
  `slide(instrument, fromHz, toHz, ms)` for one that changes pitch, and `start(instrument, hz)`
  / `stop(instrument)` for one that lasts. Pass `Sound.SILENT` to run without
  audio.
- Make a new sound by adding a line to `Sound.Instrument`: a wave and four numbers from
  0 to 15.
- Add colours to `Palette` and use their indices in the background and the
  drawing helpers.
- Adjust `TICK_NANOS` in `Game.FrameTimer` to change the simulation speed.

## Credits

The sound chip is **reSID**, an emulator of the MOS 6581 SID of the Commodore 64,
written by Dag Lem and ported to Java by Ken Händel, with work by Antti Lankila.
It is the `resid` package of [JaC64](https://github.com/catseye/JaC64), included
here unchanged in `src/resid`.

## License

Copyright (C) 2026 Luicuelo

This program is free software; you can redistribute it and/or modify it under the
terms of the GNU General Public License as published by the Free Software
Foundation; either version 2 of the License, or (at your option) any later
version. It comes without any warranty. See [LICENSE](LICENSE).

reSID is copyright (C) 1999-2004 Dag Lem, under the same license.