# Changelog

## 0.1.0

Initial release.

- Pi tool window hosting an interactive Pi CLI session, backed by the IDE terminal emulator with a
  console fallback.
- Editor and project view actions: send selection, ask about selection, explain, fix, add files to
  the prompt.
- IDE context published to a JSON file and exposed to the CLI as `PI_IDE_CONTEXT_FILE`.
- Settings page under **Settings | Tools | Pi AI Agent** for the executable, arguments, working
  directory, environment variables and prompt templates.
