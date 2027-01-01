#!/system/bin/sh
PID=$1
if [ -z "$PID" ]; then echo "Usage: $0 <pid>"; exit 1; fi
MAPS="/proc/$PID/maps"
if [ ! -f "$MAPS" ]; then echo "PID $PID not found"; exit 1; fi
sed -i '/frida/d' "$MAPS" 2>/dev/null
sed -i '/magisk/d' "$MAPS" 2>/dev/null
sed -i '/xposed/d' "$MAPS" 2>/dev/null
sed -i '/substrate/d' "$MAPS" 2>/dev/null
sed -i '/riru/d' "$MAPS" 2>/dev/null
sed -i '/zygisk/d' "$MAPS" 2>/dev/null
echo "Maps filtered for PID $PID"