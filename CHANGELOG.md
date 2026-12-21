# Changelog

## 2.3.9

- Channels whose guide is missing from the server's XMLTV (e.g. Sky Stories) now get the short guide of the single channel (`get_short_epg`) in the lists, the channel panel and the guide grid, not only in the player.
- Player guide: the description of the highlighted programme is shown in full on the right, scrollable with ▲ ▼ (up to 1500 characters kept instead of 400).
- Channel panel: if the highlight disappears while scrolling, the focus goes back to the highlighted channel instead of a random place.

## 2.3.8

- Fix: after closing and reopening the app the password was asked again. The saved login is now written immediately (not lazily), the secure storage is retried if the Keystore fails at start, a one-off "invalid login" answer from the server is retried before asking, and if the login screen does appear it is pre-filled with the saved user and password.

## 2.3.7

- Live player channel panel: after 10 s without pressing anything the focus returns to the channel being played; ▶ no longer loses the focus (the video box could take it); under the video box the guide of the channel you are scrolling is shown (current programme and the next ones).

## 2.3.6

- Live player: the channel panel (opened with Back or ◀, video shrunk at the top right) now has the same lists as TV Live (favorites, recent, all channels, categories) and the current programme with a progress bar for every channel; ▶ enters the channels, ◀ goes back to the lists, OK picks and goes full screen.
- Fixed the highlighted channel getting lost: lists that are already loaded are refreshed in place instead of being replaced by a loading screen, and the first arrow key now restores the focus in the player too.

## 2.3.5

- Live player: Back on the full-screen channel now shrinks the video into a small box at the top right (same stream, so single-connection subscriptions are fine) while you pick another channel in the list; OK on a channel goes full screen, a second Back leaves the player.

## 2.3.4

- Live TV: fewer freezes. Larger buffer (30-60 s, starts after 2.5 s of video), faster detection of a dead connection (10 s) and automatic restart of the channel when the stream stays stuck for 10 s.

## 2.3.3

- New titles window: each new movie or series now shows its poster, rating and plot (movie plots load as you scroll). ▲ ▼ scroll the list.

## 2.3.2

- New titles: when the movie or series lists are updated, a window shows the movies and series added since the last update (nothing is shown the first time, or after changing account).
- TV guide: a panel under the grid shows time, title and description of the programme on the selected channel. In the reminders window (hold OK or Menu on a channel) the full description of the focused programme is shown on the right; ▶ enters the text, ▲ ▼ scroll it, ◀ goes back to the list.

## 2.3.1

- Viewing history for movies and series: position, duration, date of the last viewing and whether the title was watched to the end are kept (they used to be dropped when an episode ended).
- Series page: a "Resume S1E3 at 12:30" / "Next: S1E4" button, the page opens on the right season and episode, each episode shows "Watched" or its position with a progress bar and the date, and a "3/10 watched" count. Playback continues across seasons.
- Movie page: "Stopped at 45:12 of 2:37:01 (29%)" with date and progress bar, or "Watched on …".
- Movie and series lists: ▶ on started titles, ✓ on watched movies, progress bar on movies. "Started" lists every started title, also finished ones; hold OK there to remove one.
- Home "Continue watching": progress bar and percentage; when an episode ends the next one is proposed.

## 2.3.0

- Movie and series pages: star rating and score, plus every detail the provider supplies (genre, director, cast, country, release date, running time, age rating, original title, video and audio quality) and a Trailer button when YouTube or a browser is available. Plot and details scroll with ▲ ▼ on the remote; series have a "Info" button that opens the full plot and details.
- Movie/series player: ▼ moves to the bottom buttons (◀ ▶ choose, OK presses, ▲ or Back return to the video); pausing with OK puts the focus on the Resume button.
- TV guide: the channel lists are shown on the left as in Live TV; ▶ enters the grid, ◀ goes back to the lists.
- Settings: account card on the left, buttons grouped by topic on the right.
- Movies and series: fixed the frequent "invalid response from the server" error. Some providers redirect every request to a different machine holding a slightly different copy of the file; the player now stays on the first one for the whole title. Other temporary errors are retried automatically (up to 8 times), resuming from the same point.
- Lists are also refreshed when they are more than 2 days old (the TV guide after 24 hours), including when the app comes back to the foreground after being left open.

## 2.2.2

- Live player: in the Guide panel the programmes can be selected; OK on an upcoming one sets or removes its reminder 🔔 (the description of the focused programme is shown).
- Fixed a crash opening the guide on channels whose guide lists the same programme twice.
- Recordings are saved as .ts (no more MP4 conversion, which failed on many channels); the HLS playlist text no longer ends up inside the file, which made it unreadable. Smaller app (the MP2 decoder and converter are gone).

## 2.2.1

- Live player on TV: when the bottom bar is shown, ◀ ▶ OK move between its buttons (Channels, Guide, Pause, Options…) instead of opening the list or guide; Back closes the bar.
- Recordings: the video is copied as is instead of being re-encoded (channels with non-square pixels, e.g. SD 16:9 or HD 1440x1080, failed to convert on Fire TV); conversion is also much faster. The last conversion error is shown in the recordings list.
- Pause live TV: more patient reconnection for single-connection subscriptions, both when pausing and when going back to live.
- Profiles can be renamed (Settings → Rename profile); the active profile is always shown below the channel list.

## 2.2.0

- TV guide reminders: hold OK (or Menu) on a channel, pick an upcoming programme; a notice appears a minute before it starts (dialog with the app open, notification otherwise) and opens the channel.
- Recording of the live channel being watched (Options → Record, or the Record key), saved by default as .mp4 in Download/Lumen (converted when the recording ends; kept as .ts if conversion fails), or on a USB drive / SD card, or any folder on phones. Recordings interrupted by closing the app or switching off are converted at the next launch. Uses the same connection as playback. Stops at the end of the programme, on channel change or when leaving the player.
- Recordings list in Settings: play back or delete.
- Pause live TV: Play/Pause (or the Pause button) keeps downloading the channel to a temporary file; resume watches it delayed, "Back to live" returns to the live edge. Same single connection.
- MP2 audio (common on TV channels) is decoded in software (JLayer) so recordings can be converted to MP4 with AAC audio.

## 2.1.7

- Phones: full-screen video (system bars hidden while playing).
- Phones: « » buttons in the TV guide to change the time slot by touch.
- Phones: compact layout for home, movie and series pages; the series Favorites button is always reachable.
- Player buttons scroll instead of going off-screen.
- The intro animation can be skipped with OK or a tap.
- Hint for adding channels to favorites; translated favorites option in the live player.

## 2.1.6

- Anonymous random install ID in the usage counts, to count installs and active users.

## 2.1.5

- Fixed an out-of-memory crash while refreshing the TV guide.
- Miscellaneous improvements.

## 2.1.4

- Anonymous usage counts: on launch (once a day) and on a few features (play live/movie/series, search, favorites, TV guide, playback error) the app sends a fixed event name, app name, version, "android" and device language to candelab.net/stats. No identifier, no account or viewing data. See "Privacy" in the README.

## 2.1.3

- Miscellaneous improvements.

## 2.1.2

- Login screen is now scrollable so the sign-in button is always reachable on phones; keyboard Done signs in.

## 2.1.1

- Settings: buttons laid out in an ordered two-column grid.
- Clearer dialogs (exit/renewal) and visible press feedback on buttons.
- "Check for updates" now shows its result in an on-screen message.

## 2.1.0
- In-app update from GitHub Releases: a button in Settings downloads and installs the new APK (same signature, so user data is kept).
- Automatic update check every 5 launches, with a 5-second on-screen notice.
- Channel/VOD lists and guide now refresh every 5 launches (was 3).

## 2.0.0
- Renamed everything to Lumen (package `com.lumen.app`).
- Server address is now entered on the sign-in page; no server is built into the app.
- Generic IPTV player: public EPG fallback is optional and follows the device country.
- Built-in Help page in Settings.
- Translations: en, it, es, fr, de, pt, ru, tr, pl, nl.
