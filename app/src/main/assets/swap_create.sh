F=/data/kage_swap.img
swapoff $F 2>/dev/null
rm -f $F
dd if=/dev/zero of=$F bs=1M count=__MB__ 2>&1 | tail -n 1
chmod 600 $F
if mkswap $F >/dev/null 2>&1 && swapon $F 2>/dev/null; then
  echo "Swap file active (direct)"
else
  L=$(losetup -f)
  if [ -n "$L" ] && losetup $L $F && mkswap $L >/dev/null && swapon $L; then
    echo "Swap file active via $L"
  else
    echo "FAILED to enable swap file (kernel/toolbox unsupported)"
    rm -f $F
  fi
fi
cat /proc/swaps
