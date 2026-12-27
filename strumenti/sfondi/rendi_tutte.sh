#!/bin/bash
# Rese finali a 1440x3200: strumenti/sfondi/rendi_tutte.sh cartella [piante...]. Serve bpy 5.3.1 (vedi docs/MANUTENZIONE.md).
# Turni brevi: dopo 25 minuti lascia il blocco condiviso e aspetta 10 minuti.
cd "$(dirname "$0")"; P="${BPY:-$HOME/.cache/ortix-launcher/blender/v/bin/python}"; D=$1; shift; mkdir -p "$D"
[ $# = 0 ] && set -- edera vite glicine passiflora gelsomino felce monstera circuito ipomea gigante
export ATTESA=${ATTESA:-5400}
trap '../pesante.sh --rilascia' EXIT
inizio=0
for p in "$@"; do
  [ -f "$D/$p.png" ] && continue
  if [ $inizio != 0 ] && [ $((SECONDS - inizio)) -gt 1500 ]; then ../pesante.sh --rilascia; echo "pausa"; sleep 600; inizio=0; fi
  if [ $inizio = 0 ]; then ../pesante.sh --prendi || exit 75; inizio=$SECONDS; fi
  t=$SECONDS; ../pesante.sh "$P" genera.py $p "$D/tmp" 3200 ${CAMPIONI:-36} 4 > "$D/$p.log" 2>&1 && mv "$D/tmp/$p.png" "$D/$p.png"
  echo "$p $((SECONDS - t)) s"
done
