#!/bin/bash
# Neues Spiel starten und bis zur Namenseingabe vorspulen
cd /home/claude/hosttest/test
./start.sh
for i in $(seq 120); do grep -q "Scene_Title" probe.log && break; sleep 0.5; done
sleep 2
for i in $(seq 200); do
  grep -q "Scene_Name" probe.log && { echo "Namenseingabe erreicht"; exit 0; }
  ./k.sh Return 1 0.5
done
echo "Namenseingabe NICHT erreicht"; exit 1
