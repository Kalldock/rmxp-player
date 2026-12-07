#!/bin/bash
# snap.sh <name>  – internes Bild der Engine (480x320) speichern
echo "/home/claude/hosttest/test/$1.png" > /home/claude/hosttest/test/snap.req
for i in $(seq 40); do [ -f /home/claude/hosttest/test/snap.req ] || break; sleep 0.25; done
