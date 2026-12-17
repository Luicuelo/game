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
| `Model` | A model of the world: n sprites, a relative position per sprite, an anchor and a direction; `paint()` paints it |
| `Sprite` | A picture of one or more frames, with per-direction frames, animation and a colour per frame |
| `SpriteBuilder` | The game's pictures as text outlines (`#` solid, `*` 75%, `X` 50%, `x` 25%, `.` 15%); rotation of bodies and curves; `hull()` and `flame()` build the ship's sprites |
| `Palette` | Named colours as packed RGB, shared by model and picture, no JavaFX dependency |
| `Direction` | The eight grid directions, with turns and opposites |
| `Images` | Loads images from the classpath; a missing file answers `null`, never throws |
| `ImageOps` | Mirrors, quarter-turn rotations and region copies, as plain pixel loops |
| `Sound` | The audio contract the rules see: clips, tones, noise, `SILENT` |
| `JavaFxSound` | Plays audio files from `/game/sounds/` through JavaFX `AudioClip` |
| `Synthesizer` | Synthesizes tones (200–800 Hz), white-noise bursts and a sustained hiss on a Java Sound thread |
| `GameSound` | Composes the two bridges behind the `Sound` interface |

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
javac -d build --module-path "path\to\javafx-sdk-21.0.8\lib" --add-modules javafx.controls,javafx.graphics,javafx.media src\game\*.java
Copy-Item -Recurse src\game\sounds build\game\sounds
```

Linux (bash):

```bash
javac -d build --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls,javafx.graphics,javafx.media src/game/*.java
cp -r src/game/sounds build/game/
```

The classes are written to `build/`. `javac` does not copy resources, so the
`sounds` folder is copied next to the classes: the audio loader reads it from
the classpath. Put your own images in `src/game/images/` and copy that folder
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
        Model.java         a model: sprites, relative positions, anchor, direction
        Sprite.java        frames, directions, animation, colour per frame
        SpriteBuilder.java the game's pictures, outlines to frames, rotation
        Palette.java       named colours, no JavaFX dependency
        Direction.java     the eight grid directions
        Images.java        classpath image loading
        ImageOps.java      mirrors, rotations, region copies
        Sound.java         the audio contract
        JavaFxSound.java   audio files through JavaFX
        Synthesizer.java   tones and noise through the Java Sound API
        GameSound.java     composes both audio bridges
        sounds/            audio files (.wav)
build/                     compiled classes and resources (generated, not versioned)
```

## Building your own game

- Replace `Simulation`: `step(cells, iterations)` advances the simulation,
  `paint(cells)` paints what the world should show. The animation loop calls
  them through `WorldRenderer.step()` and `WorldRenderer.paint()`.
- Define pictures as text outlines in `SpriteBuilder` and return them ready to
  stamp, as `SpriteBuilder.hull()` and `SpriteBuilder.flame()` do: frames per
  direction, a colour per frame. Assign frames to directions with
  `Sprite.setFrameForDirection` and animate with `Sprite.nextFrame`.
- Compose each visible thing as a `Model`: its sprites, a relative position per
  sprite and its direction; `place()`, `face()`, `show()` and `step()` set its
  anchor, direction, visible sprites and animation, and `Model.paint()` stamps
  every shown sprite in the frame of its direction, its relative position
  turned with the model.
- Load PNGs with `Images.load` and stamp them with `CellGrid.stampImage`;
  derive variants with `ImageOps` (mirrors, rotations, region copies).
- Play sounds from the rules through the `Sound` field: `play("file.wav")`,
  `playTone(pitch)` with pitch in [0, 1], `playNoise(ms, volume)` for a decaying
  burst, `startNoise(volume)` / `stopNoise()` for a sustained hiss. Pass
  `Sound.SILENT` to run without audio.
- Add colours to `Palette` and use their indices in the background and the
  drawing helpers.
- Adjust `TICK_NANOS` in `Game.FrameTimer` to change the simulation speed.

## License

Released under the MIT License. See [LICENSE](LICENSE).