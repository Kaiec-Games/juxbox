#!/bin/zsh
# Frames raw phone screenshots for Google Play (1080x1920, 9:16) with a caption.
# Usage: ./frame.sh screens/raw/01.png "Caption text" [out-name]
set -e
here=${0:A:h}
raw=${1:A}; caption=$2; out=${3:-${raw:t:r}}
F=$here/../app/src/main/res/font
tmp=$(mktemp -d)
cat > $tmp/f.html <<HTML
<!doctype html><html><head><meta charset="utf-8"><style>
@font-face{font-family:Fredoka;src:url("file://$F/fredoka.ttf")}
html,body{margin:0;width:1080px;height:1920px;overflow:hidden}
body{background:radial-gradient(circle at 15% 0%,#6b3a1f 0,transparent 45%),radial-gradient(circle at 100% 100%,#4a2a8a 0,transparent 50%),#1B1446;
 font-family:Fredoka;display:flex;flex-direction:column;align-items:center}
h1{color:#fff;font-size:76px;font-weight:600;line-height:1.12;text-align:center;margin:96px 70px 0;max-width:940px}
.phone{margin-top:60px;width:640px;border-radius:56px;padding:16px;background:#2A2165;box-shadow:0 30px 80px rgba(0,0,0,.55)}
.phone img{display:block;width:100%;border-radius:42px}
</style></head><body><h1>$caption</h1><div class="phone"><img src="file://$raw"></div></body></html>
HTML
"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --disable-gpu --hide-scrollbars \
  --force-device-scale-factor=1 --allow-file-access-from-files --window-size=1080,1920 \
  --screenshot=$here/screens/$out.png file://$tmp/f.html 2>/dev/null
magick $here/screens/$out.png -alpha off $here/screens/$out.png
rm -rf $tmp; echo "screens/$out.png"
