# Pi AI Agent for PyCharm

A JetBrains plugin that runs the **Pi** AI coding agent inside PyCharm, modelled on the way the
Claude Code plugin works: the CLI does the thinking, the IDE gives it a home and feeds it context.

The plugin only depends on the platform module, so the same build installs into IntelliJ IDEA,
WebStorm, GoLand and the rest of the family.

## What it does

| Feature | Details |
| --- | --- |
| **Pi tool window** | An interactive Pi session on the right-hand side, rendered by the IDE's terminal emulator so TUI output, colours and keyboard input all work. |
| **Send selection** | <kbd>Ctrl+Alt+Shift+S</kbd> types `@src/app.py#L12-20` into Pi's prompt without submitting, so you can finish the sentence yourself. |
| **Ask / Explain / Fix** | Right-click in the editor → **Pi**. Ask a question about the selection, or fire one of the prompt templates straight at Pi. |
| **Add files to context** | Right-click files in the project view or an editor tab → **Add to Pi Context**. |
| **IDE context** | The active file, selection and open editors are published as JSON and handed to the CLI, so Pi can see what you see without being told. |
| **Settings** | **Settings \| Tools \| Pi AI Agent**: executable, arguments, working directory, environment variables, prompt templates. |

Open the tool window with <kbd>Ctrl+Alt+Shift+P</kbd> (<kbd>Cmd+Alt+Shift+P</kbd> on macOS).

## Requirements

- A JetBrains IDE, build 242 (2024.2) or newer.
- The `pi` CLI on your `PATH`, or an absolute path to it configured in settings.

## What the plugin gives the CLI

Every session is launched with these environment variables on top of the inherited environment:

| Variable | Value |
| --- | --- |
| `PI_IDE` | `jetbrains` |
| `PI_IDE_NAME` | e.g. `PyCharm 2024.2.5` |
| `PI_IDE_VERSION` | the IDE version |
| `PI_IDE_PROJECT_ROOT` | absolute path of the open project |
| `PI_IDE_CONTEXT_FILE` | path of the JSON context snapshot (omitted when context sharing is off) |

The context file is rewritten whenever the selection or the active editor changes, and looks like
this:

```json
{
  "project": { "name": "proj", "root": "/home/dev/proj" },
  "activeFile": { "path": "src/app.py", "absolutePath": "/home/dev/proj/src/app.py", "language": "Python" },
  "selection": { "startLine": 12, "endLine": 20, "text": "def main():\n    ..." },
  "openFiles": ["src/app.py", "tests/test_app.py"]
}
```

It lives under the IDE system directory (`PathManager.getSystemPath()/pi-ide/`), never inside your
project, so it cannot end up in a commit. Turn it off in settings if you would rather Pi saw
nothing.

The CLI needs no special support for any of this: without it the plugin is still a terminal that
knows how to type `@file#L10-20` for you.

## Building

```bash
./gradlew build          # compile + tests
./gradlew runIde         # launch a sandbox PyCharm with the plugin installed
./gradlew buildPlugin    # build/distributions/*.zip, installable via "Install Plugin from Disk..."
./gradlew verifyPlugin   # JetBrains plugin verifier against the recommended IDEs
```

The IntelliJ SDK is downloaded from JetBrains' servers on first build, so the machine running the
build needs access to `download.jetbrains.com` and `cache-redirector.jetbrains.com`.

## Layout

```
src/main/kotlin/ai/pi/jetbrains/
├── actions/      editor, project view and session actions
├── ide/          IDE context snapshot, JSON encoding, publishing
├── session/      command line construction, terminal and console runners, session service
├── settings/     persistent settings and the settings UI
└── toolwindow/   the Pi tool window
```

The session layer has two runners. `TerminalPiRunner` is the default and links against the bundled
terminal plugin; `ConsolePiRunner` takes over when that plugin is disabled or its API is not what
we expect, trading TUI rendering for a plain console with an input line.

## Roadmap

Things the Claude Code plugin does that this one does not do yet:

- Reviewing Pi's edits in the IDE diff viewer instead of the terminal.
- Sending diagnostics (inspection results) along with the file context.
- A bidirectional channel so the CLI can ask the IDE to open files or apply edits.
