# SurakshaNet

Offline-first emergency survival app for Android.
Works without internet using Wi-Fi Direct mesh networking.

## What it does

- Mesh Chat: Send messages between phones without internet
- SOS Button: Emergency alert sent to all nearby devices
- Medical Guide: First aid instructions stored offline
- AI Assistant: Survival tips without internet
- Morse Signals: Flashlight and vibration signalling
- Scam Detector: Detect fake messages and scams (needs internet)

## How to open this project

Since this repo contains the app folder contents directly:

1. Download ZIP from GitHub (Code → Download ZIP)
2. Extract the ZIP
3. On your PC create a new folder called: SurakshaNet
4. Inside it create another folder called: app
5. Copy everything from the ZIP into the app folder
6. Open Android Studio → Open → select the SurakshaNet folder
   
## How to run it

1. Download or clone this repository
2. Open in Android Studio
3. Add your Gemini API key in ClaudeApiService.java (Note: You can add api key from Claude as well or any other platform as per your convenience but if you do so then change the link given below api key placeholder too.)
4. Build and install on Android phone (Android 5.0 or higher)
5. Enable Wi-Fi Direct on all devices
6. Open app on two or more phones and connect via Find Peers

## Built with

- Java + XML (Android)
- Wi-Fi Direct for peer-to-peer communication
- Google ML Kit for screenshot text reading
- Google Gemini API for scam detection
- SQLite for offline message storage.
