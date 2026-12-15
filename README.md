# Orchard Care — Multi-Fruit Field Guide

A Java Android app prototype for the FYP. It works offline and does not need a local AI model, network service, account, or API key.

## Working app flow

- Choose Apple, Mango, Citrus, Grape, Pomegranate, Strawberry, or Tomato.
- Take or choose a close photo of the affected fruit only. The user confirms the subject; without an image model the app cannot automatically reject unrelated photos. It checks brightness, contrast, and focus and can apply a simple display enhancement.
- Select fruit symptoms, add a custom symptom description if needed, and indicate how many fruits are affected. A transparent local rule guide ranks fruit disease profiles and shows selected signs that matched.
- Review an attention level, treatment and care steps, precautions, alternatives, and further-reading references.
- Browse crop knowledge cards, save and reopen checks, clear history, and share a plain-text field report.

## Important limitation

The app does not infer disease from photo pixels. Its diagnosis guidance is based on the symptoms a person selects, and the attention level is a simple rule estimate. This is not a trained CNN/Transformer model, Grad-CAM, or a professional plant diagnosis. Photo enhancement is for viewing only. Photos are not uploaded or retained in scan history.

## Build and run

Open the project in Android Studio and run the `app` configuration on a phone or emulator. From PowerShell, build with `.\gradlew.bat assembleDebug`. The project uses Java 17 source compatibility, AGP 9.1.1, Gradle 9.3.1, compile SDK 37, and min SDK 23.

Disease guide references are linked in the app and should be reviewed with local agricultural guidance before making treatment decisions.
