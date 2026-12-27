"""Uso: python genera.py pianta cartella [altezza] [campioni] [fili] [x0,x1,y0,y1]"""
import os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from base import *
import piante

nome, dove = sys.argv[1], sys.argv[2]
alto, camp, fili = (int(x) for x in ((sys.argv[3:6] + ['800', '24', '2'][len(sys.argv) - 3:])[:3]))
t = time.time()
pulisci()
r = piante.PIANTE[nome](alto)
print('scena', round(time.time() - t, 1), 's')
rendi(os.path.join(dove, nome + '.png'), alto, camp, fili, ritaglio=[float(x) for x in sys.argv[6].split(',')] if len(sys.argv) > 6 else None, **r)
print('tutto', round(time.time() - t, 1), 's')
