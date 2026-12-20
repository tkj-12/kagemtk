for c in /sys/devices/system/cpu/cpu[0-9]*; do
  n=${c##*/}
  o=$(cat $c/online 2>/dev/null)
  f=$(cat $c/cpufreq/scaling_cur_freq 2>/dev/null)
  echo "$n|${o:-na}|${f:-0}"
done
