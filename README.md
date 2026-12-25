# Game

A minimal framework for simple 2D games in JavaFX: a closed world of cells
painted onto a canvas, sprites and images stamped over it, and sound effects
from audio files or synthesized on the fly.

Out of the box it shows a small ship model walking across the world, with
`Start` / `Pause` / `Iteration` / `Reset` controls. Everything else — the
simulation, the sprites, the sounds — is meant to be replaced when you build
your own game.

There is no build tool: the project is compiled with plain `javac` and run with
`java`, pointing `--module-path` at a local JavaFX SDK.

## How it works

All painting happens inside `CellGrid`; nothing is drawn on the canvas directly.

1. `CellGrid` owns a background layer of palette indices (0–255) and a BGRA
   framebuffer. The world is closed: right joins left and bottom joins top, so
   anything stamped over an edge appears on the opposite side.
2. Each picture is built in layers: `CellGrid.paint()` writes the background,
   then `Simulation.paint()` paints its models and each `Model.paint()` stamps
   its sprites (`stamp`) and images (`stampImage`) on top, mixing colours by
   intensity or alpha.
3. `WorldRenderer` uploads the framebuffer to a `WritableImage` with a single
   `setPixels` call and draws it on the `Canvas`. It also offers drawing
   helpers (`drawPoint`, `drawLine`, `drawRect`, `fillRect`, `drawCircle`,
   `fillCircle`) that write palette indices into the background.
4. `Simulation` is the replaceable part: `step()` advances the simulation, and
   `FrameTimer` keeps it at 60 ticks per second regardless of the screen
   refresh rate (0, 1 or several ticks per pulse, capped at four).

## The pieces

| Class | What it does |
|-------|--------------|
| `Game` | JavaFX application: window, toolbar, animation loop |
| `WorldRenderer` | Flushes the framebuffer to the canvas; drawing helpers |
| `CellGrid` | Background layer, framebuffer, sprite and image stamps, toroidal wrap |
| `Simulation` | Replaceable game model: `step()`, `paint()` |
| `Model` | A model of the world: n sprites, a relative position per sprite, an anchor, a direction, a speed and the current frame of each sprite; `step()` moves it when it is its turn, `paint()` paints it and `collisions()` tells which others it touches |
| `Sprite` | A picture of one or more frames (stills of its animation), stored as bitmaps: one per frame and direction, and a colour per frame. It never changes, so several models can share it |
| `Drawings` | The game's pictures as text: `#` is the contour and the other marks are fills with their intensity (`*` 75%, `X` 50%, `x` 25%, `.` 15%) |
| `SpriteBuilder` | Turns the drawings into sprites; see [How a sprite is turned](#how-a-sprite-is-turned) |
| `Palette` | Named colours as packed RGB, shared by model and picture, no JavaFX dependency |
| `Direction` | The eight grid directions, with turns and opposites |
| `Images` | Loads images from the classpath; a missing file answers `null`, never throws. Also mirrors, quarter-turn rotations and region copies, as plain pixel loops |
| `Sound` | The audio contract the rules see: clips, notes, `SILENT` |
| `Sound.Instrument` | How a sound is: one of the four waves of the SID and its envelope (attack, decay, sustain, release) |
| `Sound.Note` | The twelve notes and their frequency in each octave: `Note.A.hz(4)` is 440 Hz |
| `Sound.Tune` | Notes for one instrument, played one at each call, over and over: the march of the invaders |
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
| `--width`     | 800     | canvas width in pixels     |
| `--height`    | 600     | canvas height in pixels    |
| `--cell-size` | 2       | size of one cell in pixels |

```bash
java --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls,javafx.graphics,javafx.media -cp build game.Game --width=1024 --height=768 --cell-size=4
```

Frames that would need more than 128 MB of pixels fall back to the default
800 × 600 canvas, and invalid values fall back to their defaults with a message on
standard error.

## Project layout

```
src/
    game/
        Game.java          JavaFX application: window, toolbar, animation loop
        WorldRenderer.java frame upload and drawing helpers
        CellGrid.java      background, framebuffer, stamps, toroidal wrap
        Simulation.java    replaceable game model (a ship walking across the world)
        Model.java         a model: sprites, relative positions, anchor, direction, speed
        Sprite.java        frames, bitmaps per direction, colour per frame
        Drawings.java      the game's pictures, drawn as text
        SpriteBuilder.java turns the drawings into sprites
        Palette.java       named colours, no JavaFX dependency
        Direction.java     the eight grid directions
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

- Replace `Simulation`: `step(cells, iterations)` advances the simulation,
  `paint(cells)` paints what the world should show. The animation loop calls
  them through `WorldRenderer.step()` and `WorldRenderer.paint()`.
- Draw pictures as text in `Drawings` and add a method to `SpriteBuilder` that
  returns them ready to stamp, as `hull(scale)` and `invader(kind, scale)` do:
  call `spriteOf` with one drawing and one colour per frame, and the number of
  directions: 8, 4, or 1 for a picture that never turns.
- Compose each visible thing as a `Model`: its sprites, a relative position per
  sprite, the ticks between one move and the next, the cells of each move and its
  inertia, the ticks it takes to turn one eighth or to change speed. The rules say
  what the model wants, `aimAt()` for its direction and `setTargetTicksPerMove()`
  for its speed, and call `step()` on every tick: the model turns, moves, changes
  frame and changes speed when it is time for it, and answers whether it moved.
  The faster it goes, the further ahead of its anchor it is painted. `place()` sets
  its position at once, `face()` its direction and `show()` its visible sprites.
  `collisions(models, cells)` answers which models of a list it touches: rectangles
  first, then cell by cell. `setSolid()` leaves a sprite out, such as a flame. `Model.paint()` stamps
  every shown sprite in the bitmap of its direction, its relative position
  turned with the model.
- Load PNGs with `Images.load` and stamp them with `CellGrid.stampImage`;
  derive variants with its other methods (mirrors, rotations, region copies).
- Play sounds from the rules through the `Sound` field: `play("file.wav")` for an
  audio file, `play(instrument, hz, ms)` for a note, with `Note` to name it, and `start(instrument, hz)`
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