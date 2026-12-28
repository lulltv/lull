# Lull's Home button service, as it is

Lull is a launcher for Android TV and Google TV. Android TV sends the remote's Home button to its own home screen, and the only way another launcher can answer it is an accessibility service. That is a lot to ask of anyone, so here is the whole service to read.

These two files are copied unchanged from Lull 0.1.6:

| File | What it is |
|---|---|
| [`HomeButtonService.kt`](HomeButtonService.kt) | The service: all of its code, about 90 lines |
| [`home_service.xml`](home_service.xml) | What the service asks Android for |

## What it asks Android for

From `home_service.xml`:

- `canRequestFilterKeyEvents="true"`: Android passes it the remote's button presses.
- `accessibilityEventTypes="typeWindowStateChanged"`: Android tells it when another window comes to the front, with the name of the app. No other kind of event is asked for.
- `canRetrieveWindowContent="false"`: it cannot read what is on the screen.

It is declared in the app like this, and is off until you switch it on in the TV's Accessibility settings:

```xml
<service
    android:name=".home.HomeButtonService"
    android:exported="true"
    android:label="@string/home_service_label"
    android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
    <intent-filter>
        <action android:name="android.accessibilityservice.AccessibilityService" />
    </intent-filter>
    <meta-data
        android:name="android.accessibilityservice"
        android:resource="@xml/home_service" />
</service>
```

## What it does with it

From `HomeButtonService.kt`:

- A button press that is not Home is handed straight back (`return false`) and nothing else happens with it.
- Home opens Lull.
- When the TV's own home screen comes to the front anyway, it opens Lull after it. This is the fallback for TVs that keep the Home button to themselves.
- Nothing is saved, logged or sent anywhere. The service has no network code.

## What this page cannot prove

The rest of Lull is not open source, and the app on Google Play is built from a private repository. So these files show what the service is, and you cannot check from this page alone that the app on your TV contains exactly this code.

What you can check yourself on a TV with adb: `adb shell dumpsys accessibility` lists the service with the events it receives and what it is allowed to do.

## Using this code

It is published to be read. © SealedPulse; all rights reserved. If you want to use it in a project of your own, write to contact@lulltv.app.

Questions and problems: [open an issue](https://github.com/lulltv/lull/issues/new/choose) or write to contact@lulltv.app.
