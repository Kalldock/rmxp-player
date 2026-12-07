# encoding: utf-8
# RMXP Player: Ruby 1.8 compatibility for RPG Maker XP (RGSS1) games.
#
# RPG Maker XP shipped Ruby 1.8.1; mkxp-z runs the scripts on Ruby 3.1.
# Syntax differences are rare in practice, but a few core methods changed
# their meaning silently. This patch restores the 1.8 behaviour of the ones
# old XP scripts depend on. It is only loaded for RGSS1 games.

class Array
  # 1.8: ["A","s","h"].to_s == "Ash"  (1.9+: '["A", "s", "h"]')
  # Used e.g. by keyboard name entry scripts that keep the name as an array
  # of characters (Pokémon Feuergrün: player name).
  def to_s
    join
  end

  def nitems
    compact.size
  end unless method_defined?(:nitems)

  def choice
    sample
  end unless method_defined?(:choice)

  def indexes(*idx)
    values_at(*idx)
  end unless method_defined?(:indexes)
  alias indices indexes unless method_defined?(:indices)
end

class Hash
  # 1.8: Hash#index(value) returned the key (removed in 3.0)
  def index(value)
    key(value)
  end unless method_defined?(:index)

  def indexes(*keys)
    values_at(*keys)
  end unless method_defined?(:indexes)
end

class Object
  # 1.8: Object#type == Object#class (only if a class doesn't define its own)
  def type
    self.class
  end unless method_defined?(:type)
end

module Kernel
  # 1.8 'require "jcode"' / 'require "win32api"' do nothing useful here
  alias __rmxpp_require require
  def require(name)
    n = name.to_s.downcase
    return false if n == "jcode" || n == "win32api" || n == "dl" || n == "win32ole"
    __rmxpp_require(name)
  end
  private :require
end
