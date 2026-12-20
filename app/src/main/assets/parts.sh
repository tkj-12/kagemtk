echo "=== INFO ==="
D=""
for d in /dev/block/by-name /dev/block/platform/*/by-name /dev/block/platform/*/*/by-name; do
  [ -d "$d" ] && { D=$d; break; }
done
echo "DIR=$D"
echo "SLOT=$(getprop ro.boot.slot_suffix)"
echo "BAT=$(cat /sys/class/power_supply/battery/capacity 2>/dev/null)"
echo "=== LIST ==="
[ -n "$D" ] && ls $D
