mhz() { v=$(cat "$1" 2>/dev/null); echo $(( ${v:-0} / 1000 )); }
echo "=== ROOT ==="
id
echo
echo "=== PERANGKAT ==="
echo "Model     : $(getprop ro.product.manufacturer) $(getprop ro.product.model)"
echo "Android   : $(getprop ro.build.version.release) (SDK $(getprop ro.build.version.sdk))"
echo "Build     : $(getprop ro.build.display.id)"
echo "ABI       : $(getprop ro.product.cpu.abi)"
echo "SoC/HW    : $(getprop ro.hardware)"
echo "Platform  : $(getprop ro.board.platform)"
echo "MTK plat  : $(getprop ro.mediatek.platform)"
echo "Chipname  : $(getprop ro.hardware.chipname)"
echo "SELinux   : $(getenforce 2>/dev/null)"
echo
echo "=== KERNEL ==="
uname -a
echo
echo "=== CPU ==="
grep -m1 -i hardware /proc/cpuinfo
echo "Online    : $(cat /sys/devices/system/cpu/online 2>/dev/null)"
for c in /sys/devices/system/cpu/cpu[0-9]*; do
  n=${c##*/}
  if [ -d "$c/cpufreq" ]; then
    echo "$n: $(mhz $c/cpufreq/scaling_cur_freq) MHz [$(cat $c/cpufreq/scaling_governor 2>/dev/null)] min=$(mhz $c/cpufreq/scaling_min_freq) max=$(mhz $c/cpufreq/scaling_max_freq)"
  else
    echo "$n: offline"
  fi
done
echo
echo "=== GPU ==="
dumpsys SurfaceFlinger 2>/dev/null | grep -m1 "GLES"
for d in /sys/class/devfreq/*; do
  [ -d "$d" ] && echo "devfreq $(basename $d): cur=$(cat $d/cur_freq 2>/dev/null) gov=$(cat $d/governor 2>/dev/null)"
done
[ -r /proc/gpufreq/gpufreq_opp_freq ] && echo "gpufreq : $(cat /proc/gpufreq/gpufreq_opp_freq | tr '\n' ' ')"
[ -r /sys/kernel/ged/hal/gpu_utilization ] && echo "GPU util: $(cat /sys/kernel/ged/hal/gpu_utilization)"
echo
echo "=== SUHU ==="
for z in /sys/class/thermal/thermal_zone*; do
  t=$(cat $z/temp 2>/dev/null)
  echo "$(cat $z/type 2>/dev/null): $(( ${t:-0} / 1000 )) C"
done | head -n 12
echo
echo "=== MEMORI ==="
head -n 3 /proc/meminfo
echo
echo "=== BATERAI ==="
echo "Level: $(cat /sys/class/power_supply/battery/capacity 2>/dev/null)%  Temp(x0.1C): $(cat /sys/class/power_supply/battery/temp 2>/dev/null)"
