FU=vendor/xiaomi/redwood/proprietary/vendor/etc/faceunlock
if [ -f "$FU/resources.zip.part00" ] && { [ ! -f "$FU/resources.zip" ] || [ -n "$(find "$FU" -name "resources.zip.part*" -newer "$FU/resources.zip")" ]; }; then
    cat "$FU"/resources.zip.part* > "$FU/resources.zip"
fi
unset FU
