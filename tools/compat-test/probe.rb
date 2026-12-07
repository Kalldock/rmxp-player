# Test-Sonde (nur für den Kompatibilitätstest, nicht Teil der App)
$__probe = File.open("/home/claude/hosttest/test/probe.log", "a")
$__probe.sync = true
def __plog(s); $__probe.puts("[#{Graphics.frame_count}] #{s}"); end
module Graphics
  class << self
    alias __probe_update update
    def update
      __probe_update
      if Graphics.frame_count % 5 == 0 && File.exist?("/home/claude/hosttest/test/snap.req")
        target = File.read("/home/claude/hosttest/test/snap.req").strip
        File.delete("/home/claude/hosttest/test/snap.req")
        b = Graphics.snap_to_bitmap; b.to_file(target); b.dispose
        __plog("SNAP #{target}")
      end
      if Graphics.frame_count % 10 == 0 && File.exist?("/home/claude/hosttest/test/battle.req") && $scene.is_a?(Scene_Map)
        tid = File.read("/home/claude/hosttest/test/battle.req").to_i
        File.delete("/home/claude/hosttest/test/battle.req")
        $game_temp.battle_calling = true; $game_temp.battle_troop_id = tid
        $game_temp.battle_can_escape = true; $game_temp.battle_can_lose = true; $game_temp.battle_proc = nil
        __plog("TEST-HARNESS battle troop #{tid}")
      end
      if Graphics.frame_count % 10 == 0 && File.exist?("/home/claude/hosttest/test/eval.req")
        code = File.read("/home/claude/hosttest/test/eval.req"); File.delete("/home/claude/hosttest/test/eval.req")
        r = (eval(code) rescue "ERR #{$!.class}: #{$!.message}")
        __plog("EVAL #{r.inspect[0,400]}")
      end
      sc = $scene.class.name rescue "?"
      if sc != $__last_scene
        __plog("SCENE #{$__last_scene} -> #{sc}")
        $__last_scene = sc
      end
      if Graphics.frame_count % 120 == 0 && defined?($game_map) && $game_map && $game_player
        party = ($game_party.actors.map { |a| "#{a.name}/L#{a.level}/HP#{a.hp}" }.join(",") rescue "?")
        __plog("STATE map=#{$game_map.map_id} pos=#{$game_player.x},#{$game_player.y} party=[#{party}] name=#{$game_variables[4].inspect rescue '?'} screen=#{Graphics.width}x#{Graphics.height}")
      end
    end
  end
end
module Kernel
  alias __probe_print print
  def print(*a); __plog("PRINT #{a.join.inspect}"); __probe_print(*a); end
  alias __probe_p p
  def p(*a); __plog("P #{a.inspect}"); __probe_p(*a); end
end
module Audio
  class << self
    %w[bgm_play bgs_play me_play se_play].each do |m|
      alias_method "__probe_#{m}", m
      define_method(m) { |*a| __plog("AUDIO #{m} #{a[0]}") unless m == "se_play" && $__probe_quiet_se; send("__probe_#{m}", *a) }
    end
  end
end
__plog("PROBE loaded, Ruby #{RUBY_VERSION}")
