# RMXP Player – Absicherung gegen Abstürze in Spiel-Skripten.
#
# Viele XP-Spiele setzen in Window_*#refresh "self.contents = nil", wenn eine
# Liste leer ist, und rufen später trotzdem draw_item auf (z. B. Feuergrün:
# Beutel-Seite im Ziel-Fenster mit Links/Rechts gewechselt, dann Item benutzt
# -> "undefined method `font' for nil" in Window_Item). Auf dem PC stürzt das
# genauso ab. Hier wird draw_item in dem Fall einfach übersprungen – ohne
# Inhalt gibt es nichts zu zeichnen.
module RMXPPlayerFixes
  module SafeDrawItem
    def draw_item(*args, &blk)
      return nil if respond_to?(:contents) && contents.nil?
      super
    end
  end

  @done = false
  def self.install
    return if @done
    # Graphics.update can already run while the script list is still being
    # loaded; wait until the Main script has set $scene (all classes exist).
    return if $scene.nil?
    @done = true
    return unless defined?(::Window_Base)
    ObjectSpace.each_object(Class) do |c|
      begin
        next unless c < ::Window_Base
        next unless c.instance_methods(false).include?(:draw_item) ||
                    c.private_instance_methods(false).include?(:draw_item)
        c.prepend(SafeDrawItem)
      rescue Exception
      end
    end
  rescue Exception
  end
end

module Graphics
  class << self
    alias_method :__rmxpp_fix_update, :update
    def update(*args)
      RMXPPlayerFixes.install
      __rmxpp_fix_update(*args)
    end
  end
end
