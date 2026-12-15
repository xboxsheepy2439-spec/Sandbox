# Sandbox QoL

Modular client-side Fabric mod for Minecraft 1.21.11 (Fabric Loader 0.20.1, Fabric API 0.141.7+1.21.11, Loom 1.14).

## Build

    gradle wrapper --gradle-version 9.2.0   # once, then commit the generated wrapper files
    ./gradlew build

The jar is written to `build/libs/`. CI builds on every push and uploads the jars as an artifact.

## Config

Settings are saved to `config/sandboxqol.json` automatically (every few seconds when changed, and on exit).
If the file cannot be parsed it is moved to `sandboxqol.json.bak` and defaults are used.

## Controls

- **Right Shift** opens and closes the ClickGUI (change `guiKey` in the config file).
- Left click a feature to toggle it, right click to expand its settings, middle click to bind a key
  (Backspace/Delete clears, Escape cancels).
- Drag a panel header to move it, right click a header to collapse it, mouse wheel scrolls long panels.
