wm size __W__x__H__
[ "__D__" != "0" ] && wm density __D__
nohup sh -c 'sleep 18; wm size reset; wm density reset' >/dev/null 2>&1 </dev/null &
echo $!
