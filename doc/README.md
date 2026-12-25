<h2 align="center"><b>NewPipe Pro</b></h2>
<h4 align="center">An unofficial, modified build of <a href="https://github.com/TeamNewPipe/NewPipe">NewPipe</a>, the libre lightweight streaming front-end for Android.</h4>

<p align="center">
<a href="https://github.com/dtomayly/NewPipe/releases/latest"><img src="https://img.shields.io/github/v/release/dtomayly/NewPipe" alt="Latest release"></a>
<a href="https://github.com/dtomayly/NewPipe/actions/workflows/ci.yml"><img src="https://github.com/dtomayly/NewPipe/actions/workflows/ci.yml/badge.svg?branch=dev&event=push" alt="Build status"></a>
<a href="https://www.gnu.org/licenses/gpl-3.0"><img src="https://img.shields.io/badge/License-GPL%20v3-blue.svg" alt="License: GPLv3"></a>
</p>

<p align="center"><a href="#what-is-different">What is different</a> &bull; <a href="#screenshots">Screenshots</a> &bull; <a href="#installation-and-updates">Installation and updates</a> &bull; <a href="#features">Features</a> &bull; <a href="#building">Building</a> &bull; <a href="#license">License</a></p>

> [!IMPORTANT]
> This is a personal fork. It is **not affiliated with, endorsed by or supported by TeamNewPipe or NewPipe e.V.** "NewPipe" is a registered word mark of NewPipe e.V.
>
> Please don't report problems with this build to the NewPipe project. The official app is available at [newpipe.net](https://newpipe.net).

## What is different

**Playback**
* When YouTube refuses a stream with a 403 error, the stream is loaded again instead of stopping the video
* The position in a video is kept when the app is closed after pausing
* Returning to a video that plays in the background opens it directly, and live video can stay loaded in the background

**What's New feed**
* The feed can be updated in the background, at an interval you choose
* Livestreams stay in the feed after importing subscriptions

**Look**
* A bottom bar with labels (the tabs can be moved back to the top in the appearance settings)
* Lighter icons, rounded buttons, dialogs and thumbnails
* The watched part of a video is shown on the edge of its thumbnail

**Updates**
* The app looks for new versions in the releases of this repository

## Screenshots

[<img src="/assets/screenshots/feed.png" alt="What's New" width=200>](/assets/screenshots/feed.png)
[<img src="/assets/screenshots/video.png" alt="Video page" width=200>](/assets/screenshots/video.png)

## Installation and updates

Download the APK from the [latest release](https://github.com/dtomayly/NewPipe/releases/latest) and install it. It needs Android 6 or newer.

The app has its own package name, `org.schabi.newpipe.dtomayly`, so it is installed next to the official NewPipe and doesn't replace it. To take your data along:
1. In the official app, open Settings > Backup and restore > Export database
2. In this app, open Settings > Backup and restore > Import database and choose that file

To be told about new versions, allow the update check when the app asks, or turn it on in Settings > Updates. Tapping the notification downloads the new APK in your browser; open it to install the update.

### APK info

This is the SHA-256 fingerprint of the certificate all releases of this fork are signed with:
```
3D:03:06:DF:39:2A:C7:71:06:AC:11:25:04:88:09:D5:AF:56:C9:79:AC:7B:D2:43:BD:DC:40:A2:9A:0D:FE:C0
```
It differs from the one of the official app, so neither app can be installed as an update of the other.

## Supported services

* YouTube ([website](https://www.youtube.com/)) and YouTube Music ([website](https://music.youtube.com/)) ([wiki](https://en.wikipedia.org/wiki/YouTube))
* PeerTube ([website](https://joinpeertube.org/)) and all its instances (open the website to know what that means!) ([wiki](https://en.wikipedia.org/wiki/PeerTube))
* Bandcamp ([website](https://bandcamp.com/)) ([wiki](https://en.wikipedia.org/wiki/Bandcamp))
* SoundCloud ([website](https://soundcloud.com/)) ([wiki](https://en.wikipedia.org/wiki/SoundCloud))
* media.ccc.de ([website](https://media.ccc.de/)) ([wiki](https://en.wikipedia.org/wiki/Chaos_Computer_Club))

## Features

Everything NewPipe offers, for example:

* Watch videos at resolutions up to 4K
* Listen to audio in the background, only loading the audio stream to save data
* Popup mode (floating player, aka Picture-in-Picture)
* Watch live streams
* Show/hide subtitles/closed captions
* Search videos and audios (on YouTube, you can specify the content language as well)
* Enqueue videos (and optionally save them as local playlists)
* Show/hide general information about videos (such as description and tags)
* Show/hide next/related videos
* Show/hide comments
* Search videos, audios, channels, playlists and albums
* Browse videos and audios within a channel
* Subscribe to channels (yes, without logging into any account!)
* Get notifications about new videos from channels you're subscribed to
* Create and edit channel groups (for easier browsing and management)
* Browse video feeds generated from your channel groups
* View and search your watch history
* Search and watch playlists (these are remote playlists, which means they're fetched from the service you're browsing)
* Create and edit local playlists (these are created and saved within the app, and have nothing to do with any service)
* Download videos/audios/subtitles (closed captions)
* Open in Kodi
* Watch/Block age-restricted material

## Building

```
./gradlew :app:assembleDebug
```
builds a debug APK. Releases are built by the [Release APK workflow](/.github/workflows/release.yml), which starts when the version in [ProjectConfig.kt](/buildSrc/src/main/kotlin/ProjectConfig.kt) is changed on the `dev` branch.

## Credits

NewPipe is made by [TeamNewPipe](https://github.com/TeamNewPipe/NewPipe) and its many contributors. If you like the app, please consider [donating to them](https://newpipe.net/donate).

The readme files in other languages in the [doc](/doc) folder describe the original NewPipe, not this fork.

## License
[![GNU GPLv3 Image](https://www.gnu.org/graphics/gplv3-127x51.png)](https://www.gnu.org/licenses/gpl-3.0.en.html)

Like NewPipe, this fork is free software: you can use, study, share and improve it at will. Specifically, you can redistribute and/or modify it under the terms of the [GNU General Public License](https://www.gnu.org/licenses/gpl.html) as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
