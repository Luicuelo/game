# Game

A minimal base for simple 2D games in JavaFX, in the style of the classic arcade machines: a world of
cells, with walls or with its edges joined, painted onto a canvas; sprites drawn as text, which turn,
move and collide; and sound effects from audio files or synthesized on the fly.

The engine is one package, `engine`, and there are four examples that use it, one package each:

- **`ship`** is the smallest that uses nearly every part: a ship flies and fires at some targets, which explode
  and appear somewhere else. The ship follows the mouse, `W` or the up arrow thrusts, and a mouse button or
  the space bar fires a bullet that follows the mouse too, but turns very little. With the `Keyboard` switch
  on, `A` and `D`, or the left and right arrows, turn the ship instead of the mouse.
- **`snake`** is a whole game: a caterpillar crawls from square to square and grows with each apple it eats.
  If it bites itself it explodes and loses one of its three lives. The arrows or `WASD` turn it.
- **`marsh`** shows the materials of the ground: two tanks, for two players, fight among ruins, which stop them, and ponds,
  which slow them down. Their shells bounce off the walls and fly over the water, and each hit scores a point. The yellow tank turns with `A` and `D`, goes forward with `W` and fires with the space bar; the pink one,
  with the left, right and up arrows and `Control`.
- **`hive`** is a game of ball and bricks: a ball takes a hive apart, comb by comb, and the player keeps it out of
  the water with a leaf. The nearer the edge of the leaf it falls, the more it leans. The left and right arrows, or `A`
  and `D`, move the leaf, and the space bar throws the ball.

In all of them, `Start` goes full screen and `Pause` leaves it, `Iteration` advances a single tick and `Reset` starts
again; `Enter` presses `Start` and `Esc` presses `Reset`.

To begin a game of your own there is one more package, **`newgame`**: the same classes as the examples, but empty.
It runs as it is, and shows a world with nothing in it.

It is meant to be copied: each game takes its own copy, keeps `engine` and `resid`, and fills in `newgame`.

There is no build tool: the project is compiled with plain `javac` and run with
`java`, pointing `--module-path` at a local JavaFX SDK.

## How it works

All painting happens inside `CellGrid`; nothing is drawn on the canvas directly.

1. `CellGrid` owns a background layer of palette indices (0–255) and a
   picture with one colour per cell. Its `Wrap` says which edges are joined, so that anything
   stamped over one of them appears on the opposite side: `NONE`, four walls, as in the examples; `EW`, right with
   left; or `ALL`, also top with bottom.
2. Each picture is built in layers, and `Simulation.paint()` keeps their order. First it calls the
   `paintLayers()` of the game, which calls `Entities.paint()`: it goes through the entities in the order of its enum `Layer`, and
   each `Entity.paint()` stamps its sprites (`stamp`) into the grid's stamped
   layer; `CellGrid.paint()` then mixes that layer over the background into the
   picture, and the `paintImages()` of the game, if it has one, stamps the images over it by alpha.
3. `WorldRenderer` copies the picture to a `WritableImage` of one pixel per cell
   and draws it on the `Canvas`, magnified without smoothing: it is the only one that knows of pixels. `Game` owns it and the
   `Simulation`, and neither knows the other: on each pulse it calls
   `simulation.paint()` and then `renderer.show(cells)`.
4. `Simulation` is what each game extends, as `ShipSimulation`: `step()` advances the game, and
   `FrameTimer` keeps it at 60 ticks per second regardless of the screen
   refresh rate (0, 1 or several ticks per pulse, capped at four).

## The pieces

| Class | What it does |
|-------|--------------|
| `Game` | JavaFX application: window, toolbar, animation loop; it makes the world and keeps the keyboard and the mouse up to date for the rules. Each game extends it with its title and its simulation and, if it needs them, the joined edges (`wrap()`) and more controls in the toolbar (`controls()`) |
| `Simulation` | The simulation of a game, which each one extends: it writes `step()` and `paintLayers()` and, if it has images, `paintImages()`. `Game` makes a new one with each new world |
| `Keyboard` | The keys held down right now (`isDown()`), the last one of them (`lastHeld()`) and the last one pressed, held or not (`lastPressed()`); the shell translates the toolkit's keys into its own |
| `Mouse` | The cell where the mouse is and whether a button is held down |
| `WorldRenderer` | Shows the picture of a `CellGrid` on the canvas, each cell as a square block |
| `Shapes` | Points, lines, rectangles and circles on the ground: each one gives its cells a colour and a `Material`. The snake makes its field with them |
| `CellGrid` | Background and stamped layers, the material of each cell (`materialAt()`), the picture they make, sprite and image stamps, and which edges are joined (`Wrap`) |
| `Material` | What a cell is made of: nothing, wall, water. It says what the cell is; what happens there is up to the rules of each entity |
| `GroundBuilder` | Lays the colours and the materials of the world from a drawing made of text, where each character is a square of several cells. What is left over around it is its border |
| `Entity` | An entity of the world: an anchor, a direction, a speed and some pieces, each one a sprite with its relative position, the ticks of each frame and whether it is seen; a state machine of its own (`addStates()` adds the states and goes into the first one, `setDuration()` says how long one lasts and which one comes next, `setState()` changes the state, and `onStateEntered()` and `onStateExited()` say what happens on entering it and on leaving it); `step()` moves it when it is its turn, `paint()` paints it and `onCollision()` and `onNear()` tell it what to do when it touches others or has them near. `onMaterial()` tells it what to do before entering a material, such as `stay()` or `bounce()`, which also works against another entity, and `hasMaterial()` looks for one in a direction. `onAhead()` does the same before touching other entities, so that they do not go through each other. `addFixedPiece()` adds a piece that does not go round with the heading, `setHitRadius()` makes it collide by a small square instead of its picture, and `wouldCover()` looks for a free place |
| `Layers` | The entities of a game, in layers, which each game extends with its `Entities`. `step()` gives all of them their tick, in the order in which they were assigned, and `paint()` paints them in the order of their enum |
| `EntityPilot` | Takes an entity to what it wants: it keeps the heading and the speed to reach, and brings the real ones closer, the heading at each turn and the speed at each move. It moves the entity only in the eight main directions, in the sixteen, or at any angle. `turnRight()` and `turnLeft()` turn it with the keys. With `moveBySquares()` it takes it from square to square, without stopping or turning in between |
| `Counter` | A number painted on the grid, for scores and lives |
| `GameOver` | The words of the end, which grow with a sad tune: each letter is an `Entity`, `letters()` gives them to be painted and `show()` brings them out |
| `Sprite` | A picture of one or more frames (stills of its animation), stored as bitmaps: one per frame and direction, and a colour per frame. Its `Directions` say how many it has bitmaps for: 1, 4, 8 or 16. It never changes, so several entities can share it |
| `SpriteBuilder` | Turns drawings made of text into sprites: `#` is the contour and the other marks are fills with their intensity (`*` 75%, `X` 50%, `x` 25%, `.` 15%). `spriteOf()` turns the drawings to every direction, `spriteOfDrawings()` takes those of all the directions already made, `mirrored()` exchanges left and right, and `letter()` makes a letter; see [How a sprite is turned](#how-a-sprite-is-turned) |
| `CommonDrawings` | Letters, digits and an explosion, for any game |
| `Palette` | Named colours as packed RGB, shared by the rules and the picture, no JavaFX dependency |
| `Direction` | The sixteen directions, with turns and opposites |
| `Images` | Loads images from the classpath; a missing file answers `null`, never throws. Also mirrors, quarter-turn rotations and region copies, as plain pixel loops. Its `CellImage` holds one and stamps it on the grid, one pixel per cell |
| `Sound` | The audio contract the rules see: clips, notes, `SILENT` |
| `Sound.Instrument` | How a sound is: one of the four waves of the SID and its envelope (attack, decay, sustain, release). It has some for any game, and each game makes its own |
| `Sound.Note` | The twelve notes and their frequency in each octave: `Note.A.hz(4)` is 440 Hz |
| `Sound.Tune` | Notes for one instrument, played one at each call, over and over: a march, a melody |
| `Synthesizer` | Plays instruments on an emulated SID, the sound chip of the Commodore 64, with three voices at the same time |
| `GameSound` | Implements `Sound`: plays the audio files from `/engine/sounds/` through JavaFX, and leaves the instruments to `Synthesizer` |
| `resid` (package) | reSID, the emulator of the SID; see [Credits](#credits) |

Each example has the same classes, and so does `newgame`:

| Class | What it does |
|-------|--------------|
| `ShipGame`, `SnakeGame`, `MarshGame`, `HiveGame`, `NewGame` | The one to run: it extends `Game` |
| `ShipSimulation`, `SnakeSimulation`, `MarshSimulation`, `HiveSimulation`, `NewSimulation` | The rules, in a class that extends `Simulation`: what the player does, what happens when things touch, the lives and the score |
| `Entities` | The factory of its entities, which are its nested classes: each one extends `Entity` with its pieces, named in an enum, its states, and what only it can do: thrust, fire, explode... It extends `Layers`, and gives each one its layer with `assignToLayer()`: `step()` gives all of them their tick, and `paint()` paints them in the order of the enum `Layer` |
| `Drawings`, `Sprites` | Its pictures as text, and the same with their colours, as sprites |
| `Scoreboard` | In `snake`, the score and the lives; in `marsh`, the score of one tank |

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
javac -d build --module-path "path\to\javafx-sdk-21.0.8\lib" --add-modules javafx.controls,javafx.graphics,javafx.media src\engine\*.java src\ship\*.java src\snake\*.java src\marsh\*.java src\hive\*.java src\newgame\*.java src\resid\*.java
Copy-Item -Recurse src\engine\sounds build\engine\sounds
Copy-Item src\engine\game.css build\engine
```

Linux (bash):

```bash
javac -d build --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls,javafx.graphics,javafx.media src/engine/*.java src/ship/*.java src/snake/*.java src/marsh/*.java src/hive/*.java src/newgame/*.java src/resid/*.java
cp -r src/engine/sounds build/engine/
cp src/engine/game.css build/engine/
```

The classes are written to `build/`. `javac` does not copy resources, so the
`sounds` folder and `game.css`, the look of the toolbar, are copied next to the
classes: the game reads them from the classpath. Put your own images in `src/engine/images/` and copy that folder
the same way.

## Run

Windows (PowerShell):

```powershell
java --module-path "path\to\javafx-sdk-21.0.8\lib" --add-modules javafx.controls,javafx.graphics,javafx.media -cp build ship.ShipGame
```

Linux (bash):

```bash
java --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls,javafx.graphics,javafx.media -cp build ship.ShipGame
```

For the other examples, run `snake.SnakeGame`, `marsh.MarshGame` or `hive.HiveGame` instead, and for the empty game, `newgame.NewGame`. Named parameters are appended after the main class:

| Parameter     | Default | Meaning                    |
|---------------|---------|----------------------------|
| `--width`     | 1200    | canvas width in pixels     |
| `--height`    | 900     | canvas height in pixels    |
| `--cell-size` | 3       | size of one cell in pixels |

```bash
java --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls,javafx.graphics,javafx.media -cp build ship.ShipGame --width=1024 --height=768 --cell-size=4
```

Frames that would need more than 128 MB of pixels fall back to the default
1200 × 900 canvas, and invalid values fall back to their defaults with a message on
standard error. A width or height that is not a multiple of the cell size is cut
down to the closest multiple below it; a width or height below 3 pixels is invalid.

## Project layout

```
src/
    engine/                the engine: every class of the first table
        game.css           look of the toolbar
        sounds/            audio files (.wav)
    ship/                  example: a ship that fires at targets; run ShipGame
    snake/                 example: the caterpillar; run SnakeGame
    marsh/                 example: two tanks among walls and water; run MarshGame
    hive/                  example: a ball that breaks a hive; run HiveGame
    newgame/               an empty game, to begin yours; run NewGame
    resid/                 emulator of the SID chip, unchanged
build/                     compiled classes and resources (generated, not versioned)
```

## Building your own game

- Copy the project and begin in the package `newgame`: rename it and its classes `NewGame` and `NewSimulation`, and put your title in
  `title()`. Look at the examples while you write, `ship` if things move freely or `snake` if they go from square
  to square; nothing depends on them, so they can be deleted at any time.
- Fill in `NewSimulation`, which extends `Simulation`: `step(iterations)` advances the game and
  `paintLayers()` stamps what the world should show into the grid. The animation loop
  of `Game` calls them.
- Draw pictures as text in `Drawings` and add a method to `Sprites` that
  returns them ready to stamp, as `hull(scale)` and `target(scale)` do:
  call `SpriteBuilder.spriteOf` with one drawing and one colour per frame, and its
  `Directions`: `SIXTEEN`, `EIGHT`, `FOUR`, or `ONE` for a picture that never turns. If each direction needs its own
  drawings, as the head of the caterpillar, call `spriteOfDrawings` with all of them in a row: the frames of the
  north, those of the next direction... It also takes a scale for each frame, for things that grow.
- Write a class that extends `Entity`, in `Entities`, for each visible thing, and a
  method of `Entities` that makes it and puts it in its `Layer`, which says what it is painted over: how often and how
  much it moves, `ticksPerMove` and `cellsPerMove`, how often and how much it
  turns, `ticksPerTurn` (1 unless given) and `degreesPerTurn` (22.5 unless given). `addPiece(name, sprite, x, y, frameTicks)` gives it each
  of its sprites, at a position relative to its anchor, with the ticks that each frame
  is seen, and the name, a value of an
  enum of its own that implements `PieceName`, is how the other methods call that piece. The rules say
  what the entity wants to its `pilot`: `aimAt()` to go to a cell and `setTargetTicksPerMove()`
  for its speed. An entity moves only in the eight main directions unless its pilot is told
  `allowSixteenDirections()`, as the ship, or `allowAnyAngle()`, as its bullets. The simulation calls `entities.step()` on every tick, and each entity in a `Layer` takes its own `step()`: it turns, moves
  and changes speed when it is time for it, and answers whether it moved.
  The faster it goes, the further ahead of its anchor it is painted. `place()` sets
  its position at once, `face()` its direction and `showOnly()` its visible pieces.
  Each entity has an enum of states, which implements `StateName`. `addStates(State.values())` adds them all, after the pieces, and the
  entity goes into the first one. `setDuration(name, ticks, next)` says how many ticks one lasts and the one that comes
  after it; without it, a state lasts for ever. `animationTicks(piece)` gives the ticks of a state that lasts as long as an animation. `setState()`
  changes the state, and `onStateEntered()` and `onStateExited()` say what the entity does on entering a
  state and on leaving it, as the explosion of a target does; what
  it does on each tick goes in its `step()`. `onCollision(entities, action)` makes
  it look, at the end of every step, whether it touches any entity of a list, and do
  something with it: rectangles first, then cell by cell. `onNear(entities, distance, action)` does
  the same with those that are close, and `Entity.onCollision(ones, others, action)` sets one rule for a whole list. `setSolid()` leaves a
  piece out, such as a flame, and `setHitRadius()` forgives the brushes. The animation of a piece starts when
  the piece appears, and a change of state does not start it again if it was already seen. A state that lasts as
  long as the frames of the piece it shows, like an explosion, shows them once. `Entity.paint()` stamps
  every shown piece in the bitmap of its direction, its relative position
  turned with the entity.
- For walls, water and the like, draw the ground as text and call `GroundBuilder.lay(cells, drawing, border, tiles)`: each
  character is a square of cells, as large as the world allows, and its `Tile` gives it a colour and a `Material`. If
  some cells are left over, the drawing goes in the middle and they take the tile of the border.
  Then say what each material does to each entity, as `tank.onMaterial(Material.WALL, tank::stay)`. The entity looks at
  each cell before entering it, with the square of `setHitRadius()` or, without one, the size of its main piece. Place it
  where that square is free. Add your materials to `Material`.
- To draw the ground with numbers instead of text, use `Shapes`, as the `Field` of the snake does: `fillRect(cells, x, y, width,
  height, color, material)`.
- For a game of squares, place the entity in the centre of one and call `pilot.moveBySquares(side)`: it counts the
  others from there, and no one else has to know where they are. Then tell its pilot
  the way with `go(direction)`, whenever you like: it takes it in the next centre, and goes straight on until you give it another or call `stop()`, which waits in the next centre. What
  it has ahead, with `onMaterial()` and `onAhead()`, is looked at a whole square away, and only before setting out.
- Choose which edges of the world are joined in the method `wrap()` of your `Game`: `Wrap.NONE`, `EW` or `ALL`.
- Load PNGs with `Images.load`, wrap them in `Images.CellImage` and stamp them with
  its `stamp` in the method `paintImages()` of your simulation, which goes over everything else; derive variants with its other methods (mirrors, rotations, region copies).
- Play sounds from the rules through the `Sound` field: `play("file.wav")` for an
  audio file, `play(instrument, hz, ms)` for a note, with `Note` to name it,
  `slide(instrument, fromHz, toHz, ms)` for one that changes pitch, and `start(instrument, hz)`
  / `stop(instrument)` for one that lasts. Pass `Sound.SILENT` to run without
  audio.
- Make a new sound with `new Instrument(wave, attack, decay, sustain, release)`, a wave and four numbers from
  0 to 15, as a constant of the entity that plays it, as `Head` does with its steps. `Sound.Instrument` has
  some ready for any game.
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
