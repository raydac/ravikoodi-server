![BANNER](assets/github-social-preview.png)

[![License Apache 2.0](https://img.shields.io/badge/license-Apache%20License%202.0-green.svg)](http://www.apache.org/licenses/LICENSE-2.0)
[![Java 17+](https://img.shields.io/badge/java-17%2b-green.svg)](https://bell-sw.com/pages/downloads/#/java-17-lts)   
[![Arthur's acres sanctuary donation](assets/arthur_sanctuary_banner.png)](https://www.arthursacresanimalsanctuary.org/donate)

# Changelog

- __1.3.0 (23-nov-2026)__
    - a selected file in the folder tree can be moved to the trash. On Linux the file goes to the desktop trash, through
      KIO when the session is KDE. The file list opens wide enough to show the trash button
    - direct YouTube open lists videos that already include a soundtrack, and shows separate picture and soundtrack
      pairs
      when none do. Joining asks for confirmation, then downloads the picture and soundtrack at the same time, each with
      its own progress, into the video folder, merges them into a new file, and can be cancelled. The saved name stays
      inside that folder. If FFmpeg is missing or not allowed to run, joining explains that and where to set it
    - file open dialog offers Video, Audio, and Picture, plus a separate filter for each extension
    - timers with the same start time, or with no start time, sort in a stable order
    - links dragged from Chrome and Chromium on Linux can be dropped onto the window
    - player panel shows the newly opened link instead of the previous item
    - fixed seeking inside a served file so the player can request the next byte range without the video stopping
    - Kodi status updates no longer log a Java warning about final fields
    - stopping a screencast no longer freezes the window
    - a played file, including a clipboard picture, is dropped after it has been idle
    - volume and remote-control buttons stay responsive while Kodi answers
    - YouTube settings show whether a sign-in is saved and can set or remove it. A refused video asks for a code from
      google.com/device, and the encrypted sign-in is kept with the other settings
    - updated embedded JDK to 27.0.1.1+5
    - updated Spring Boot to 4.2.0
    - updated dependencies

- __1.2.1 (19-feb-2026)__
  - improved Youtube video ID extraction
  - updated Spring Boot to 4.0.2
  - updated embedded JDK to 25.0.2+12

[Full changelog](changelog.txt)

# Introduction

At home I use [Raspberry PI 3](https://www.raspberrypi.org/products/raspberry-pi-3-model-b/) (with installed [KODI media center](https://kodi.tv/)) to watch TV-shows and clips. There are number of browser plug-ins to open web links directly on KODI, but I need broadcast some media-content directly from my laptop. KODI supports sharing through Samba etc. but I am too lazy and like one-button solutions. So I decided to write a small easy utility to provide needed one-button way.

# How to load and start?

## Pre-built versions

| OS                                           | Download link                                                                                                                                                          | 
|----------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| ![Windows](assets/icons/win64x64.png)        | __[Application for Windows amd64 (JRE included)](https://github.com/raydac/ravikoodi-server/releases/download/1.3.0/ravikoodi-app-1.3.0-windows-jdk-amd64.zip)__       |
| ![OSX](assets/icons/macos64x64.png)          | __[Application for OSX amd64 (JRE included)](https://github.com/raydac/ravikoodi-server/releases/download/1.3.0/ravikoodi-app-1.3.0-macos-jdk-amd64.zip)__             |
| ![OSX Arm64](assets/icons/macosarm64x64.png) | __[Application for OSX aarch64 (JRE included)](https://github.com/raydac/ravikoodi-server/releases/download/1.3.0/ravikoodi-app-1.3.0-macos-jdk-aarch64.zip)__         |
| ![Linux](assets/icons/linux64x64.png)        | __[Application TAR.GZ for Linux amd64 (JRE included)](https://github.com/raydac/ravikoodi-server/releases/download/1.3.0/ravikoodi-app-1.3.0-linux-jdk-amd64.tar.gz)__ |
| ![Linux](assets/icons/appimage64x64.png)     | __[Application AppImage for Linux amd64 (JRE included)](https://github.com/raydac/ravikoodi-server/releases/download/1.3.0/ravikoodi-app-1.3.0-x86_64.AppImage)__      |
| ![Java](assets/icons/java64x64.png)          | __[Application, cross-platform JAR file](https://github.com/raydac/ravikoodi-server/releases/download/1.3.0/ravikoodi-app-1.3.0.jar)__                                 | 


You can just load needed archive, unpack in a folder and start its executable file.

## Requirements

To be working well, the application requires:
 - min 100 Mb on hard-disk
 - more or less powerful computer (especially for high bitrate screencasting)
 - pre-installed [Java 17+](https://bell-sw.com/pages/downloads/) for versions without embedded JDK image
 - pre-installed [FFmpeg](https://www.ffmpeg.org/) for screencasting

![screenshot with NIMBUS L&F](assets/screenshot.png)   

# Application

## Some technical details
It is a Spring Boot based application with embedded Jetty web server. For screencast it starts external FFmpeg application and communicate with it through loopback TCP ports. Start of application takes 5-10 seconds and just after start it eats about 300-700 Mb of RAM. For screencasting it makes screenshots so that be carefult in use on weak computers.   
![scheme](assets/architecture.png)

## How to build?
It is absolutely free and open-source application (under Apache 2.0 license), I don't ask for any fee for use of it (but you could make some donation and I would be very appreciate for that).
1. You need Maven to build project
2. Go to into project folder and call `mvn clean install` to get compiled JAR, it can be started separately through `java -jar <JAR_FILE>`
3. To get release versions, you should use `mvn clean install -Ppublish`, in the `target` folder you will find all prepared archives
4. To get SH version for Linux, you should use `mvn clean install -Ppublishsh`, in the `target` folder you will find SH version of the application

## Tune KODI
Select network settings ofyour KODI player (its appearance depends on version)   
![kodi http](assets/kodi_settings.png)   
Enable __Allow remote control via HTTP__, select address, port and access credentials.

## Processing of Youtube links
There are several ways to open Youtube links.
1. Just drag and drop a youtube link from browser to the application window.
2. Open link through menu __File->Open Youtube__
3. Save a stream through menu __Misc->Decode Youtube URL__: choose a video with sound, a silent video, a joined pair, or
   an audio track, then pick where to save the file.

By default the aplication uses KODI Youtube plugin to open links but since 1.1.11 provided way to open Youtube links as direct URLs. The way can not be recognized as very stable because Youtube can change its API. To activate it, you should select it in __Options__ dialog.   
![Youtube options](assets/youtube_options.png)

## Tune application server

Open options panel `Tools -> Options`.   
![option panel](assets/optionspanel.png)
1. In __Web server__ select in __Host__ your computer's network interface (which is visible for KODI)
2. In __Web server__ select any free port on your computer in __Port__ (it is better use port number bigger than 1024)
3. In __Kodi__ enter network address of your KODI machine in __Address__ and KODI listening port in __Port__
4. If you use any password protection for access to your KODI, enter needed credentials into __Name__ and __Password__

After listed steps, your local video server is prepared for broadcasting to KODI.

# Play content
1. Press __File tree__ icon in the button tool bar and select folder contains media-contend through File dialog.   
![file tree button](assets/tool_folders.png)
2. Select needed content in the file tree   
![select media file](assets/tree_selected_content.png)
3. If you want open the selected media file in the default system player, then click twice the media file or press button   
![start in system](assets/tool_system_play.png)
4. Press button `Play selected item on KODI` to send the media file to internal server and start broadcasting to KODI.   
![start on KODI](assets/tool_play_on_kodi.png)
5. If you have tuned screencast options (and you have provided FFmpeg) then you can start screencast   
![start screencast](assets/tool_play_screencast.png)  
