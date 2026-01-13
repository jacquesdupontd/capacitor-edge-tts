# Contributing to capacitor-edge-tts

First off, thank you for considering contributing to capacitor-edge-tts! It's people like you that make this plugin useful for the community.

## Code of Conduct

This project and everyone participating in it is expected to follow common courtesy and respect. Be kind to others.

## How Can I Contribute?

### Reporting Bugs

Before creating bug reports, please check existing issues to avoid duplicates. When you create a bug report, include as many details as possible:

- **Use a clear and descriptive title**
- **Describe the exact steps to reproduce the problem**
- **Provide specific examples** (code snippets, screenshots)
- **Describe the behavior you observed and what you expected**
- **Include your environment details**:
  - OS and version (Android version, browser, etc.)
  - Capacitor version
  - Plugin version
  - Device (real device or emulator)

### Suggesting Enhancements

Enhancement suggestions are tracked as GitHub issues. When creating an enhancement suggestion:

- **Use a clear and descriptive title**
- **Provide a detailed description of the suggested enhancement**
- **Explain why this enhancement would be useful**
- **List any alternative solutions you've considered**

### Pull Requests

1. Fork the repo and create your branch from `main`
2. If you've added code that should be tested, add tests
3. Ensure the build passes (`npm run build`)
4. Make sure your code lints (`npm run lint`)
5. Write a clear PR description

## Development Setup

### Prerequisites

- Node.js 18+ and npm
- Android Studio (for Android development)
- Xcode (for iOS development, when supported)

### Getting Started

```bash
# Clone your fork
git clone https://github.com/YOUR_USERNAME/capacitor-edge-tts.git
cd capacitor-edge-tts

# Install dependencies
npm install

# Build the plugin
npm run build

# Watch for changes during development
npm run watch
```

### Testing in a Capacitor App

```bash
# In the plugin directory
npm link

# In your Capacitor app directory
npm link capacitor-edge-tts
npx cap sync
```

### Project Structure

```
capacitor-edge-tts/
├── src/                    # TypeScript source
│   ├── index.ts           # Main entry point
│   ├── definitions.ts     # TypeScript interfaces
│   └── web.ts             # Web implementation
├── android/               # Android native code
│   └── src/main/java/     # Java source files
├── ios/                   # iOS native code (future)
└── dist/                  # Built output (don't edit)
```

### Code Style

- **TypeScript**: Follow the existing code style. Run `npm run lint` to check
- **Java**: Follow standard Java conventions
- Use meaningful variable and function names
- Add comments for complex logic
- Keep functions focused and small

### Commit Messages

- Use present tense ("Add feature" not "Added feature")
- Use imperative mood ("Move cursor to..." not "Moves cursor to...")
- Limit the first line to 72 characters
- Reference issues and pull requests when relevant

Examples:
- `feat: add iOS support`
- `fix: handle empty text input`
- `docs: update installation instructions`
- `refactor: simplify audio parsing logic`

## Adding iOS Support

We welcome contributions to add iOS support! Here's what's needed:

1. Create `ios/` directory structure following Capacitor plugin conventions
2. Implement `EdgeTTSPlugin.swift` using URLSession WebSocket
3. Update `CapacitorEdgeTTS.podspec`
4. Test on real iOS devices
5. Update documentation

## Questions?

Feel free to open an issue with the "question" label if you have any questions about contributing.

## License

By contributing, you agree that your contributions will be licensed under the MIT License.
