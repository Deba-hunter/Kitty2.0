#!/usr/bin/env bash
# Optional re-export of the included Android density resources with ImageMagick 7.
set -euo pipefail
cd "$(dirname "$0")/.."
res=app/src/main/res
magick artwork/Kitty-Logo.png -filter Lanczos -resize 384x384 -strip "$res/drawable-nodpi/kitty.png"
for size in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
  density="${size%:*}"; px="${size#*:}"; mkdir -p "$res/mipmap-$density"
  magick artwork/Kitty-Logo.png -filter Lanczos -resize "${px}x${px}" -strip "$res/mipmap-$density/ic_kitty.png"
done
