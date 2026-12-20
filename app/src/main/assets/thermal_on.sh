if [ -e /proc/ppm/policy_status ]; then
  grep -i thermal /proc/ppm/policy_status | sed -n 's/[^0-9]*\([0-9][0-9]*\).*/\1/p' | while read i; do
    echo "$i 1" > /proc/ppm/policy_status && echo "PPM policy $i: on"
  done
fi
for z in /sys/class/thermal/thermal_zone*; do
  [ -w "$z/mode" ] || continue
  if [ "$(cat $z/mode 2>/dev/null)" = "disabled" ]; then
    echo enabled > $z/mode 2>/dev/null && echo "zone ${z##*/}: enabled"
  fi
done
for s in thermal_manager thermald thermalloadalgod mtk_thermal thermal-engine thermalservice; do
  if [ "$(getprop init.svc.$s)" = "stopped" ]; then
    start $s && echo "service $s: started"
  fi
done
