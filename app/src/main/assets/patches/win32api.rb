# encoding: utf-8
# mkxp-z Android compatibility patch: Win32API
# PC games call Windows DLL functions through Win32API. Those don't exist on
# Android, so this stub answers the common ones and returns 0 for the rest.
#
# RMXP Player additions:
#  * GetAsyncKeyState / GetKeyState / GetKeyboardState answer with the real
#    state of the physical keyboard (USB/Bluetooth) instead of always 0.
#    Many RPG Maker XP games (e.g. keyboard name entry scripts by Cybersam,
#    used in Pokémon Feuergrün) read the keyboard only this way.
#  * SetWindowPos / MoveWindow with a new size resize the game screen, which
#    is what a smaller RGSS1 window shows on Windows (e.g. 480x320 games).
class Win32API
  INI_CACHE = {}

  # Windows virtual key code -> SDL scancode(s)
  VK_TO_SCANCODES = begin
    m = {}
    (0...26).each { |i| m[0x41 + i] = [4 + i] }                    # A-Z
    (1..9).each { |i| m[0x30 + i] = [29 + i] }                     # 1-9
    m[0x30] = [39]                                                 # 0
    (0...12).each { |i| m[0x70 + i] = [58 + i] }                   # F1-F12
    (1..9).each { |i| m[0x60 + i] = [88 + i] }                     # Numpad 1-9
    m[0x60] = [98]                                                 # Numpad 0
    m.update(
      0x08 => [42], 0x09 => [43], 0x0D => [40, 88], 0x1B => [41], 0x20 => [44],
      0x10 => [225, 229], 0x11 => [224, 228], 0x12 => [226, 230], 0x14 => [57],
      0xA0 => [225], 0xA1 => [229], 0xA2 => [224], 0xA3 => [228], 0xA4 => [226], 0xA5 => [230],
      0x25 => [80], 0x26 => [82], 0x27 => [79], 0x28 => [81],
      0x21 => [75], 0x22 => [78], 0x23 => [77], 0x24 => [74], 0x2D => [73], 0x2E => [76],
      0x6A => [85], 0x6B => [87], 0x6D => [86], 0x6E => [99], 0x6F => [84],
      0xBA => [51], 0xBB => [46], 0xBC => [54], 0xBD => [45], 0xBE => [55], 0xBF => [56],
      0xC0 => [53], 0xDB => [47], 0xDC => [49], 0xDD => [48], 0xDE => [52], 0xE2 => [100]
    )
    m
  end

  @@key_cache = nil
  @@key_cache_frame = -1
  @@async_last = {}

  LIVE_KEYS = Input.respond_to?(:live_key_states)
  KEY_EVENTS = Input.respond_to?(:key_press_events)
  MODIFIER_SCANCODES = (224..231).to_a
  SHIFT_VKS = [0x10, 0xA0, 0xA1]

  # Presses from on-screen keyboards: they press and release a key at once,
  # so the live state never shows them. They are queued and handed to the
  # game one per frame ("pressed since the last call" bit of GetAsyncKeyState).
  @@vqueue = []
  @@vcur = nil          # [scancode, shift] of the press shown this frame
  @@vcur_used = {}
  @@last_query = -100
  @@last_letter_poll = -100
  @@soft_keyboard = false

  def self.frame
    Graphics.frame_count rescue 0
  end

  # Keyboard state, refreshed once per frame. Uses the live state when the
  # engine offers it (works even in scenes that never call Input.update).
  def self.raw_keys
    f = frame
    if @@key_cache.nil? || f != @@key_cache_frame
      @@key_cache = if LIVE_KEYS
        Input.live_key_states.bytes.map { |b| b != 0 }
      else
        (Input.raw_key_states rescue nil) || []
      end
      if KEY_EVENTS
        events = Input.key_press_events
        if f - @@key_cache_frame > 5
          # nobody read the keyboard this way recently: old presses don't count
          @@vqueue.clear
        else
          events.each do |sc, sh|
            next if MODIFIER_SCANCODES.include?(sc)
            next if @@key_cache[sc]   # still held: the live state reports it
            @@vqueue << [sc, sh, f]
          end
        end
        @@vqueue.shift while @@vqueue.size > 64
        @@vcur = nil
        @@vcur_used = {}
        while (e = @@vqueue.shift)
          next if f - e[2] > 40       # too old (about a second)
          @@vcur = e
          break
        end
      end
      @@key_cache_frame = f
    end
    @@key_cache
  end

  def self.vk_down?(vk)
    vk = vk.to_i & 0xFF
    case vk
    when 0x01 then return (Input.press?(Input::MOUSELEFT) rescue false)
    when 0x02 then return (Input.press?(Input::MOUSERIGHT) rescue false)
    when 0x04 then return (Input.press?(Input::MOUSEMIDDLE) rescue false)
    end
    codes = VK_TO_SCANCODES[vk]
    return false unless codes
    keys = raw_keys
    return true if codes.any? { |c| keys[c] }
    # Shift for an upper-case character typed on the on-screen keyboard
    SHIFT_VKS.include?(vk) && @@vcur && @@vcur[1]
  end

  # Press of this key from the queue (on-screen keyboard), once per frame
  def self.virtual_press?(vk)
    raw_keys
    return false unless @@vcur && !@@vcur_used[vk]
    codes = VK_TO_SCANCODES[vk.to_i & 0xFF]
    return false unless codes && codes.include?(@@vcur[0])
    @@vcur_used[vk] = true
  end

  def self.note_query(vk)
    f = frame
    @@last_query = f
    @@last_letter_poll = f if vk >= 0x41 && vk <= 0x5A
  end

  # Opens the on-screen keyboard while the game reads letters directly
  # (e.g. a name entry), closes it again afterwards. Called every frame.
  def self.update_soft_keyboard
    f = frame
    if !@@soft_keyboard && f - @@last_letter_poll <= 2
      @@soft_keyboard = true
      (Input.text_input = true) rescue nil
    elsif @@soft_keyboard && f - @@last_letter_poll > 20
      @@soft_keyboard = false
      (Input.text_input = false) rescue nil
      (Input.gets) rescue nil
    end
  end

  # Windows returns a SHORT that is sign-extended into the 32 bit result:
  # key down = -32768 (0x8000), plus bit 0 when it went down since the last call
  def self.async_key_state(vk)
    vk = vk.to_i & 0xFF
    note_query(vk)
    down = vk_down?(vk)
    was = @@async_last[vk]
    @@async_last[vk] = down
    if down
      was && !virtual_press?(vk) ? -32768 : -32767
    else
      virtual_press?(vk) ? 1 : 0
    end
  end

  def self.key_state(vk)
    vk = vk.to_i & 0xFF
    note_query(vk)
    vk_down?(vk) ? -32768 : 0
  end

  def self.screen_resize(cx, cy)
    cx = cx.to_i; cy = cy.to_i
    return if cx <= 0 || cy <= 0
    # The game passes the outer window size. Remove typical Windows XP/7
    # frame sizes and use the first result that looks like a game resolution.
    [[6, 32], [8, 34], [6, 25], [16, 39], [0, 0]].each do |bw, bh|
      w = cx - bw; h = cy - bh
      next if w < 160 || h < 120
      if (w % 16 == 0 && h % 16 == 0) || (bw == 0)
        Graphics.resize_screen(w, h) rescue nil
        return
      end
    end
  end

  def initialize(dll, func, *_args)
    @dll = dll.to_s.downcase
    @func = func.to_s
  end

  def call(*a)
    case @func
    when "GetPrivateProfileString", "GetPrivateProfileStringA", "GetPrivateProfileStringW"
      section, key, default, buf, size, file = a
      val = Win32API.ini_value(file.to_s, section.to_s, key.to_s) || default.to_s
      if buf.is_a?(String)
        s = val.byteslice(0, [size.to_i - 1, 0].max)
        buf[0, s.bytesize] = s
        buf[s.bytesize] = "\0" if buf.bytesize > s.bytesize
        s.bytesize
      else
        val.bytesize
      end
    when "WritePrivateProfileString", "WritePrivateProfileStringA" then 1
    when "GetAsyncKeyState" then Win32API.async_key_state(a[0].to_i)
    when "GetKeyState" then Win32API.key_state(a[0].to_i)
    when "GetKeyboardState"
      buf = a[0]
      if buf.is_a?(String) && buf.bytesize >= 256
        256.times { |vk| buf.setbyte(vk, Win32API.vk_down?(vk) ? 0x80 : 0) }
      end
      1
    when "SetWindowPos"
      # SetWindowPos(hwnd, after, x, y, cx, cy, flags); SWP_NOSIZE = 1
      Win32API.screen_resize(a[4], a[5]) if (a[6].to_i & 1) == 0
      1
    when "MoveWindow"
      Win32API.screen_resize(a[3], a[4])
      1
    when "FindWindow", "FindWindowA", "FindWindowEx", "GetActiveWindow", "GetForegroundWindow", "GetDesktopWindow" then 1
    when "GetSystemMetrics"
      case a[0].to_i
      when 0 then Graphics.width
      when 1 then Graphics.height
      else 0
      end
    when "GetCursorPos", "ScreenToClient"
      buf = a.find { |x| x.is_a?(String) }
      if buf && buf.bytesize >= 8
        mx = (Input.mouse_x rescue 0).to_i
        my = (Input.mouse_y rescue 0).to_i
        buf[0, 8] = [mx, my].pack("ll")
      end
      1
    when "ShowCursor" then 0
    when "MessageBox", "MessageBoxA", "MessageBoxW"
      print(a[1].to_s) rescue nil
      1
    when "GetTickCount", "timeGetTime" then (Time.now.to_f * 1000).to_i & 0x7fffffff
    when "Sleep" then sleep(a[0].to_i / 1000.0) rescue 0; 0
    when "GetUserName", "GetUserNameA"
      buf = a[0]
      name = (System.user_name rescue "Player").to_s
      buf[0, name.bytesize] = name if buf.is_a?(String) && buf.bytesize > name.bytesize
      1
    else
      0
    end
  end
  alias Call call

  def self.ini_value(file, section, key)
    path = file.empty? ? "Game.ini" : file.sub(/^\.[\\\/]/, "")
    INI_CACHE[path] ||= begin
      h = {}
      cur = nil
      File.read(path).force_encoding("UTF-8").each_line do |l|
        l = l.strip
        if l =~ /^\[(.+)\]$/ then cur = $1.downcase
        elsif cur && l.include?("=")
          k, v = l.split("=", 2)
          (h[cur] ||= {})[k.strip.downcase] = v.strip
        end
      end
      h
    rescue StandardError
      {}
    end
    (INI_CACHE[path][section.downcase] || {})[key.downcase]
  end
end

# RMXP Player: keep the on-screen keyboard in step with the game
module Graphics
  class << self
    alias_method :__rmxpp_kb_update, :update
    def update(*args)
      __rmxpp_kb_update(*args)
      Win32API.update_soft_keyboard
    end
  end
end
