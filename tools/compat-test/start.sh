#!/bin/bash
# Startet Xvfb + Engine mit Feuergrün
export DISPLAY=:77
pkill -f "Xvfb :77" 2>/dev/null; pkill -f "bin/mkxp-z" 2>/dev/null; sleep 1
Xvfb :77 -screen 0 960x640x24 >/dev/null 2>&1 &
sleep 2
export LD_LIBRARY_PATH=/home/claude/hosttest/prefix/lib
export ALSOFT_CONF=/home/claude/hosttest/test/alsoft.ini
export LIBGL_ALWAYS_SOFTWARE=1 SDL_AUDIODRIVER=dummy
: > /home/claude/hosttest/test/probe.log
cd /home/claude/hosttest/run/feuergruen
nohup /home/claude/hosttest/dist/bin/mkxp-z /home/claude/hosttest/run/feuergruen --conf=/home/claude/hosttest/test/conf.json > /home/claude/hosttest/test/engine.log 2>&1 &
echo $! > /home/claude/hosttest/test/pid
