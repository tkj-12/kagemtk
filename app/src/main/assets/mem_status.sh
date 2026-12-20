echo "=== RAM ==="
grep -E "MemTotal|MemFree|MemAvailable|^Cached|SwapTotal|SwapFree" /proc/meminfo
echo "=== SWAP AKTIF ==="
cat /proc/swaps
echo "=== ZRAM ==="
if [ -d /sys/block/zram0 ]; then
  echo "disksize=$(cat /sys/block/zram0/disksize)"
  echo "algo=$(cat /sys/block/zram0/comp_algorithm)"
  echo "mm_stat=$(cat /sys/block/zram0/mm_stat 2>/dev/null)"
else
  echo "no /sys/block/zram0 (kernel without ZRAM)"
fi
echo "=== VM ==="
echo "swappiness=$(cat /proc/sys/vm/swappiness)"
echo "vfs_cache_pressure=$(cat /proc/sys/vm/vfs_cache_pressure)"
echo "=== SWAPFILE ==="
ls -l /data/kage_swap.img 2>/dev/null || echo "none"
df -h /data 2>/dev/null | tail -n 1
