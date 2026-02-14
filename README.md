# 📚 BoonScroll - Scroll Your Way to UPSC Success

<p align="center">
  <strong>The viral UPSC preparation app with infinite scroll experience</strong>
</p>

---

## 🎯 What is BoonScroll?

BoonScroll transforms UPSC preparation into an addictive, social-media-like scrolling experience. Instead of reading boring PDFs, students scroll through beautifully designed Q&A cards - making learning feel like browsing Instagram or TikTok.

### Why BoonScroll Will Go Viral

1. **Addictive UX**: Infinite scroll just like social media
2. **Pre-computed Content**: No waiting, instant responses
3. **Fuzzy Search**: Find anything even with typos
4. **Scales to Millions**: Elasticsearch-powered backend
5. **Fresh Content Daily**: AI generates new Q&A at 4 AM

## ✨ Features

### For Students
- 🔄 **Infinite Scroll** - Keep scrolling, keep learning
- 🔍 **Smart Search** - Fuzzy search with typo tolerance
- 📱 **Beautiful Cards** - Instagram-like Q&A cards
- 🏆 **Progress Tracking** - Track topics you've mastered
- 🌙 **Dark Mode** - Easy on the eyes

### Technical
- ⚡ **Sub-100ms Response** - Lightning fast
- 🌐 **Million User Scale** - Elasticsearch + Redis
- 🤖 **AI-Powered** - Daily content generation
- 🔒 **Secure** - Document never exposed
- 📊 **Analytics** - Popular topics, DAU tracking

## 🏗️ Architecture

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Android   │────▶│   Fastify   │────▶│Elasticsearch│
│     App     │◀────│     API     │◀────│   + Redis   │
└─────────────┘     └─────────────┘     └─────────────┘
                           │
                    Daily @ 4 AM
                           │
                    ┌──────▼──────┐
                    │   OpenAI    │
                    │  + Google   │
                    │    Docs     │
                    └─────────────┘
```

See [Architecture Documentation](docs/BOONSCROLL_ARCHITECTURE.md) for details.

## 🚀 Getting Started

### Prerequisites

- Android Studio Arctic Fox+
- Node.js 18+
- Docker (for backend services)

### Android App

```bash
# Clone the repo
git clone https://github.com/your-org/boonscroll.git

# Open in Android Studio
# Sync Gradle
# Run on device/emulator
```

### Backend API

```bash
cd backend/boonscroll-api

# Install dependencies
npm install

# Setup environment
cp .env.example .env
# Edit .env with your credentials

# Run in development
npm run dev
```

### With Docker

```bash
cd backend/boonscroll-api
docker-compose up -d
```

## 📁 Project Structure

```
boonscroll/
├── app/                    # Android App (Kotlin)
│   │   │   ├── screens/       # Screen composables
│   │   │   ├── theme/         # Material theme
│   │   │   └── viewmodel/     # ViewModels
│   │   ├── MainActivity.kt
│   │   └── UPSCMasterApp.kt
│   └── res/
│       ├── drawable/          # Icons and drawables
│       ├── mipmap/            # App icons
│       ├── values/            # Colors, strings, themes
│       └── xml/               # Backup rules
```

## Building the App

### Prerequisites
- Android Studio Hedgehog or later
- JDK 17
- Android SDK 34

### Build Commands

```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Install on device
./gradlew installDebug
```

## User Flow

1. **App Launch**: Shows splash screen, then auto-loads random topic
2. **Random Mode**: 
   - Shows 3 questions from a random UPSC topic
   - Automatically loads next random topic after 3 questions
   - Continuous learning without user input
3. **Search Mode**:
   - User types a topic in search bar
   - Fetches 20 questions for that topic
   - After completing, shows dialog with options:
     - Fetch more questions on same topic
     - Select from suggested related topics
     - Switch back to random mode

## Color Scheme

- **Primary**: #4F46E5 (Indigo)
- **Secondary**: #F59E0B (Amber)
- **Tertiary**: #7C3AED (Purple)
- **Background**: #F9FAFB (Light Gray)
- **Surface**: #FFFFFF (White)

## License

This project is proprietary software for UPSC exam preparation.
