if [ -e /proc/ppm/policy_status ]; then
  grep -i thermal /proc/ppm/policy_status | sed -n 's/[^0-9]*\([0-9][0-9]*\).*/\1/p' | while read i; do
    echo "$i 0" > /proc/ppm/policy_status && echo "PPM policy $i: off"
  done
fi
for z in /sys/class/thermal/thermal_zone*; do
  [ -w "$z/mode" ] || continue
  t=$(cat $z/type 2>/dev/null)
  case "$t" in
    *battery*|*bms*|*charger*|*usb*) continue;;
  esac
  echo disabled > $z/mode 2>/dev/null && echo "zone ${z##*/} ($t): disabled"
done
for s in thermal_manager thermald thermalloadalgod mtk_thermal thermal-engine thermalservice; do
  if [ "$(getprop init.svc.$s)" = "running" ]; then
    stop $s && echo "service $s: stopped"
  fi
done
