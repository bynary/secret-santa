# 🎄 Family Secret Santa

A festive macOS desktop app (Java / Swing) that runs the family gift exchange:

* **Family members:** add, edit and remove people; link spouses/partners; record wish lists; mark who's taking part this year.
* **Fair draws:**
  * nobody draws themselves;
  * **spouses never draw each other**;
  * **nobody gets someone they had in the last 2 years**. The number of years is adjustable in Settings.
* **Automatic November 1 delivery:** every person is sent their match by **email** and/or **text message**, with the recipient's wish list, the budget and the exchange date.
* **Festive messages, formatted per phone:** each person's *phone platform* decides how their text is sent and laid out:
  * **iPhone:** a roomy, emoji-decorated iMessage;
  * **Android:** a compact emoji text sent as SMS/MMS;
  * **Basic phone:** plain-character SMS with no emoji or curly quotes, so it shows on any phone.

  Email is an HTML holiday card.
* **Test messages:** select people on the Family tab and click **Send test message to selected**. Only those people get the real festive message, clearly marked as a test, with a pretend giftee (Rudolph). No real match is revealed, and nobody is marked as told.
* **Kept secret:** matches show as "★ it's a secret ★" unless the organizer clicks *Peek*.
* **History:** past years are stored so repeats can be avoided. You can enter years from before you had the app.
* **Festive UI:** falling snow, twinkling lights, candy-cane cards and a Christmas countdown.

![Family](docs/family.png)
![Draw](docs/draw.png)

| Email | Text messages |
|---|---|
| ![Email](docs/email.png) | ![Texts](docs/texts.png) |

## Build & install (on your Mac)

```bash
brew install openjdk@21 maven       # once
./build-mac.sh
```

This produces `target/installer/Secret Santa-1.0.0.dmg`. Open it and drag **Secret Santa** into Applications.
The app bundles its own Java runtime, so family members don't need Java installed.
The app isn't notarized, so the first time you open it, right-click it and choose **Open**.

To run it without packaging: `mvn package && java -jar target/secret-santa.jar`

## First-time setup

1. **Family tab:** add everyone, choose each person's spouse/partner, and choose how they should be contacted.
   For anyone getting a text, set their **phone platform** (iPhone, Android or basic phone).
2. **History tab:** use *Add a past year…* to enter the last two years' matches, so the app avoids repeating them.
3. **Settings tab:**
   * **Email:** click *Use Gmail* and enter your address and a Gmail **App Password**
     (Google Account → Security → 2-Step Verification → App passwords). The password is kept in your macOS Keychain.
     Then click *Send test email to me*.
   * **Texts:** the Messages app must be signed in on this Mac.
     To text **Android and basic phones**, turn on **Text Message Forwarding** for this Mac on your iPhone
     (Settings → Messages → Text Message Forwarding). iPhones are reached over iMessage without it.
   * Edit the **subject** and **personal note**, and check every format with **Preview as**.
     *Open email in browser* shows the exact email.
   * Select a few people on the Family tab and click **Send test message to selected**.
     macOS asks once for permission to control Messages; click OK.
   * Click **Turn on automatic delivery**.

## How November 1 works

Turning on automatic delivery installs a small per-user `launchd` job
(`~/Library/LaunchAgents/com.family.secretsanta.autodeliver.plist`). The job runs the app headlessly (`--auto`) every day at the hour you chose, and at login.
Each run does something only between **Nov 1 and Dec 25**:

1. It draws names if this year's draw hasn't been made yet. If the rules can't all be met (for example, a very small family), it shortens the repeat-avoidance window rather than skip the year, and logs a warning.
2. It messages **only people who haven't been told yet**.

Everyone therefore hears on November 1. If the Mac was asleep or off, or a send failed, the job catches up at the next login or on the next day's run.
Activity is logged to `~/Library/Logs/SecretSanta.log`, and a macOS notification reports the result.
The Mac must be on (or wake up) for this to work.

You can also draw and send by hand any time on the **This Year's Draw** tab, and re-send to anyone who lost their message.

## Data

Everything is kept in `~/Library/Application Support/SecretSanta/secret-santa.json`. Back this file up to keep your history.

## Development

```
mvn test          # matching-rule and delivery tests
```

| Package | Contents |
|---|---|
| `core` | `Matcher` (constraint-based draw), `NotificationService`, `AutoRunner` (headless Nov 1 job), `LaunchAgent` |
| `messaging` | `MessageFormatter` (festive layouts per format), SMTP email (Jakarta Mail), texts (AppleScript → Messages) |
| `store` | JSON persistence and Keychain password storage |
| `ui` | Swing screens and the hand-drawn festive components |
