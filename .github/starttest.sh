#!/usr/bin/env bash
# Startet die fertige Mod-Datei auf einem unsichtbaren Bildschirm. Das Spiel testet sich selbst (SelfTest.java) und
# sagt, wann ein Bild gemacht werden soll.
# Aufruf, im Ordner mod: starttest.sh <Minecraft-Version>
set -u
mc="$1"
lauf="build/mc/$mc/run"
mkdir -p "$lauf" bilder
# Ohne Grafikkarte läuft OpenGL auf dem Testrechner zuverlässiger als Vulkan (ab 26.x wählbar).
printf 'version:999999\nlang:de_de\npreferredGraphicsBackend:"opengl"\nonboardAccessibility:false\nskipMultiplayerWarning:true\nnarrator:0\nrenderDistance:4\nsimulationDistance:5\nmaxFps:60\nenableVsync:false\ntutorialStep:none\npauseOnLostFocus:false\njoinedFirstServer:true\nbobView:false\nsoundCategory_music:0.0\n' > "$lauf/options.txt"
# NaviraSOCIALS soll im Test nie den echten Server ansprechen.
mkdir -p "$lauf/config" && echo '{"server":"127.0.0.1:1"}' > "$lauf/config/navirasocials.json"
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 SDL_AUDIODRIVER=dummy ALSOFT_DRIVERS=null NAVIRA_SHARED_DIR="$PWD/$lauf/navira"
Xvfb :99 -screen 0 1280x720x24 +extension GLX +render -noreset 2> /dev/null &
sleep 2
touch start.log
(tail -n 0 -F start.log 2> /dev/null | grep --line-buffered -o 'NAVIRA_BILD .*' | while read -r _ name; do
  sleep 0.4
  import -display :99 -window root -quality 88 "bilder/$name.jpg" 2> /dev/null
done) &
starten() {
  timeout -k 20 900 gradle -Pmc="$mc" -Porg.gradle.java.installations.fromEnv=JAVA_HOME_21_X64,JAVA_HOME_25_X64 ":mc-$mc:selfTest" >> start.log 2>&1
}
starten
if ! grep -q 'NAVIRA_SELBSTTEST' start.log && grep -qE 'Could not (resolve|download|GET|HEAD)|Failed to download' start.log; then
  sleep 45
  starten
fi
grep -E 'NAVIRA_(MESSUNG|SELBSTTEST|COMBO)' start.log
if ! grep -q NAVIRA_SELBSTTEST_OK start.log; then
  import -display :99 -window root "bilder/ende.jpg" 2> /dev/null
  echo "===== ENDE DES PROTOKOLLS"
  grep -vE 'NAVIRA_BILD' start.log | grep -nE 'Mixin|mixin|Exception|Caused|naviraclient|ERROR|went wrong' | head -60
  tail -n 60 start.log
  exit 1
fi
# Warnungen, die von dieser Mod kommen, sind ebenfalls ein Fehler.
if grep -E 'WARN|ERROR' start.log | grep -i 'naviraclient' | grep -viE 'refmap|reference map' | head -20 | tee /dev/stderr | grep -q .; then
  echo "::warning title=Minecraft $mc::Warnungen von Navira Client im Protokoll"
fi
