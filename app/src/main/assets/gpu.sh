D=""
for d in /sys/class/devfreq/*; do
  case "$(basename $d)" in
    *mali*|*gpu*|*GPU*) D=$d; break;;
  esac
done
echo "DEVFREQ=$D"
if [ -n "$D" ]; then
  for f in available_frequencies available_governors governor min_freq max_freq cur_freq; do
    echo "$f=$(cat $D/$f 2>/dev/null)"
  done
fi
if [ -r /proc/gpufreq/gpufreq_opp_dump ]; then
  echo "OPPDUMP_BEGIN"; cat /proc/gpufreq/gpufreq_opp_dump; echo "OPPDUMP_END"
fi
echo "CURPROC=$(cat /proc/gpufreq/gpufreq_opp_freq 2>/dev/null | tr '\n' ' ')"
if [ -r /proc/gpufreqv2/gpu_working_opp_table ]; then
  echo "V2_BEGIN"; cat /proc/gpufreqv2/gpu_working_opp_table; echo "V2_END"
fi
echo "V2CUR=$(cat /proc/gpufreqv2/fix_target_opp_index 2>/dev/null | tr '\n' ' ')"
echo "LS_BEGIN"
ls /sys/class/devfreq /proc/gpufreq /proc/gpufreqv2 /sys/kernel/gpu /sys/kernel/ged 2>&1
echo "LS_END"
