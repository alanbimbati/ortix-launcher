"""python affianca.py uscita.png altezza immagini... : una fila."""
import sys
from PIL import Image
h = int(sys.argv[2]); I = [Image.open(f).convert('RGB') for f in sys.argv[3:]]
I = [i.resize((round(i.width * h / i.height), h), Image.LANCZOS) for i in I]
o = Image.new('RGB', (sum(i.width + 10 for i in I) - 10, h), 'white'); x = 0
for i in I: o.paste(i, (x, 0)); x += i.width + 10
o.save(sys.argv[1])
