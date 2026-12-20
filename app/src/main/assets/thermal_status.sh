echo "=== SUHU ==="
for z in /sys/class/thermal/thermal_zone*; do
  t=$(cat $z/temp 2>/dev/null)
  [ -z "$t" ] && continue
  [ "$t" -gt 1000 ] 2>/dev/null && t=$((t/1000))
  echo "$(cat $z/type 2>/dev/null): $t"
done
echo "=== ZONES ==="
for z in /sys/class/thermal/thermal_zone*; do
  m=$(cat $z/mode 2>/dev/null)
  [ -n "$m" ] && echo "${z##*/}|$(cat $z/type 2>/dev/null)|$m"
done
echo "=== PPM ==="
if [ -e /proc/ppm/policy_status ]; then
  cat /proc/ppm/policy_status 2>/dev/null
else
  echo "(no /proc/ppm/policy_status)"
fi
echo "=== SERVICE ==="
for s in thermal_manager thermald thermalloadalgod mtk_thermal thermal-engine thermalservice; do
  st=$(getprop init.svc.$s)
  [ -n "$st" ] && echo "$s: $st"
done
