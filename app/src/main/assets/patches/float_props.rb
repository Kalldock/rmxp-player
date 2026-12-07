# encoding: utf-8
# RMXP Player: exact Float values for Sprite/Plane zoom and angle.
#
# RGSS stores Sprite#zoom_x, #zoom_y, #angle (and Plane#zoom_*) as Ruby
# Floats (double precision): reading the property returns exactly the value
# that was assigned. mkxp-z keeps them as 32-bit floats, so after
#   sprite.zoom_x = 2 * 0.47244   # => reads back 0.9448819160461426
# the comparison sprite.zoom_x == 2 * 0.47244 is false.
#
# Games that wait in a loop for an animated bar to reach its target with ==
# (e.g. the HP/EXP bars in Pokémon Feuergrün's battle system) then hang
# forever. This patch remembers the assigned double and returns it as long
# as the engine still holds the same (float-rounded) value.
module RMXPPlayerExactFloat
  def self.install(klass, props)
    props.each do |prop|
      getter = :"__rmxpp_#{prop}"
      setter = :"__rmxpp_#{prop}="
      next if klass.method_defined?(getter)
      ivar = :"@__rmxpp_#{prop}"
      klass.class_eval do
        alias_method getter, prop
        alias_method setter, :"#{prop}="
        define_method(:"#{prop}=") do |v|
          instance_variable_set(ivar, v)
          send(setter, v)
        end
        define_method(prop) do
          r = send(getter)
          v = instance_variable_get(ivar)
          if v.is_a?(Numeric) && v.to_f != r && [v.to_f].pack("f").unpack1("f") == r
            v
          else
            r
          end
        end
      end
    end
  end
end

RMXPPlayerExactFloat.install(Sprite, [:zoom_x, :zoom_y, :angle])
RMXPPlayerExactFloat.install(Plane, [:zoom_x, :zoom_y]) if defined?(Plane)
