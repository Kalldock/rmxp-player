#!/bin/bash
cd /home/claude/hosttest/test
./start.sh; for i in $(seq 120); do grep -q "Scene_Title" probe.log && break; sleep 0.5; done
sleep 3; ./k.sh Return; sleep 2; ./k.sh Return; sleep 4; echo ${1:-34} > battle.req
for i in $(seq 40); do grep -q "Scene_Battle" probe.log && break; sleep 0.5; done
