ZD=/dev/block/zram0
[ -e $ZD ] || ZD=/dev/zram0
Z=/sys/block/zram0
swapoff $ZD 2>/dev/null
echo 1 > $Z/reset
if [ "__BYTES__" != "0" ]; then
  [ -n "__ALGO__" ] && echo "__ALGO__" > $Z/comp_algorithm 2>/dev/null
  echo __BYTES__ > $Z/disksize
  mkswap $ZD
  swapon $ZD
fi
cat /proc/swaps
