#!/bin/bash
# k.sh <keysym> [anzahl] [pause_s]  – Taste drücken (echtes X11-Tastaturereignis)
export DISPLAY=:77
n=${2:-1}; for i in $(seq $n); do /home/claude/hosttest/bin/xkey "$1" 120; sleep ${3:-0.4}; done
