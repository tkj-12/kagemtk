F=/data/kage_swap.img
for L in $(losetup -a 2>/dev/null | grep kage_swap | cut -d: -f1); do
  swapoff $L 2>/dev/null
  losetup -d $L 2>/dev/null
done
swapoff $F 2>/dev/null
rm -f $F && echo "Swap file removed"
cat /proc/swaps
