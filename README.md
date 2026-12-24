# Tunetrail

An unofficial Android player for music timeline card games. Scan a card, hear the song, place it
on your timeline, then reveal the answer. Not affiliated with or endorsed by the makers of Hitster.

- Scans the QR code on a card and plays the matching song, without Spotify and without ads.
- A spinning record: tap it to play or pause. Turn it with your finger at the record speed for
  normal playback, slower for slow motion, faster to skip ahead (up to 20×), or backwards to
  rewind. Holding it still stops the music. Skipping has a synthesised scratch sound.
- "Play a random song" for playing without cards.
- QR codes containing a YouTube link work too, so you can print your own cards.

## Settings

Online year check (off, unlisted cards, all songs), clip length, random start, disc top speed and
sensitivity, rewind, record speed, vibration, scratch sound, colours and disc design.

The year check asks [MusicBrainz](https://musicbrainz.org) and the iTunes search for the earliest
release and rejects years from before the artist's career. It sends them the artist and title.

## Customize

The second tab of the settings screen, simple at first with an advanced mode: ready-made themes, a random look, three save slots, any
colour, wallpapers, record designs, materials, middle shapes, markers, edges and answer card styles.

The equaliser record design moves with the music, wallpapers can be animated, and the launcher icon
follows the theme.

## How it works

Card numbers are matched to YouTube videos using the community lists in
[songseeker-hitster-playlists](https://github.com/andygruber/songseeker-hitster-playlists) (MIT),
downloaded at runtime. For cards those lists don't cover, the app takes the card's Spotify track ID
from the official card database, reads title and artist from Spotify's public embed page, and
searches YouTube. Such songs get an "i" button in the corner saying they might be wrong. Audio is resolved with
[NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor) and played with Media3.

## Build

Needs JDK 17 and the Android SDK (set `sdk.dir` in `local.properties`).

```sh
./gradlew assembleDebug                 # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest             # card link and list parsing
./gradlew connectedDebugAndroidTest     # playback speed and stream lookup, needs a device
```

## Limits

- Playing YouTube audio this way is against YouTube's terms of service, and such an app is not
  accepted on Google Play. It is meant to be installed by hand for personal use.
- When YouTube changes its site, lookups can break. Updating NewPipe Extractor usually fixes that.
- NewPipe Extractor is GPL-3.0, so if you share the app, share its source under GPL-3.0 as well.
