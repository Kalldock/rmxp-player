package com.hatkid.mkxpz.compat;

import android.content.Context;
import android.util.Log;

import com.hatkid.mkxpz.AppPaths;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * RMXP Player: compatibility fixes for old RPG Maker XP games, found with
 * Pokémon Feuergrün (Shining Advances, 2010/11) as reference game.
 *
 * Everything here only changes the launch configuration; the game folder
 * itself is never modified.
 */
public final class RmxpCompat
{
    private static final String TAG = "RMXP-Compat";
    private static final String SOUNDFONT_ASSET = "soundfonts/TimGM6mb.sf2";

    private RmxpCompat() {}

    /**
     * @param preload preload scripts (run before the game's scripts)
     * @param rtp     extra search paths (RTP list)
     */
    public static void apply(Context ctx, File gameDir, String gameId, int rgss,
                             JSONObject conf, JSONArray preload, JSONArray rtp)
    {
        // 1. Sprite/Plane zoom & angle read back exactly as assigned (RGSS
        //    behaviour). Without it Feuergrün's battles hang after the first
        //    message (HP/EXP bar animation never "arrives").
        File f = CompatSettings.on(ctx, CompatSettings.FLOAT)
            ? extractAsset(ctx, "patches/float_props.rb", "patch_float_props.rb", false) : null;
        if (f != null)
            preload.put(f.getAbsolutePath());

        // 2. Ruby 1.8 semantics XP scripts rely on (Array#to_s == join, ...).
        //    Feuergrün: player name would become ["m", "a", "x"].
        if (rgss <= 1 && CompatSettings.on(ctx, CompatSettings.RUBY18)) {
            f = extractAsset(ctx, "patches/ruby18.rb", "patch_ruby18.rb", false);
            if (f != null)
                preload.put(f.getAbsolutePath());
        }

        // 2b. Guards against crashes inside the game's own scripts
        //     (draw_item on a window whose contents were disposed).
        if (rgss <= 1) {
            f = extractAsset(ctx, "patches/rmxp_fixes.rb", "patch_rmxp_fixes.rb", false);
            if (f != null)
                preload.put(f.getAbsolutePath());
        }

        // 3. Fonts that the game ships loose in its folder (on Windows they
        //    had to be installed by hand, e.g. Feuergrün's PokemonDE.ttf) are
        //    offered to the engine through an extra search path.
        File fontPack = CompatSettings.on(ctx, CompatSettings.FONTS) ? looseFonts(ctx, gameDir, gameId) : null;
        if (fontPack != null)
            rtp.put(fontPack.getAbsolutePath());

        // 4. MIDI music: most XP games use .mid files. Bundled General MIDI
        //    soundfont (TimGM6mb, GPL) unless the user chose another one.
        try {
            File sf = CompatSettings.on(ctx, CompatSettings.MIDI) ? soundFont(ctx) : null;
            if (sf != null && !conf.has("midiSoundFont"))
                conf.put("midiSoundFont", sf.getAbsolutePath());
        } catch (Exception e) {
            Log.w(TAG, "soundfont", e);
        }

        // 5. Ruby's load path: mkxp-z puts the game folder there. A folder
        //    name with non-ASCII characters ("Pokémon Feuergrün") made Ruby
        //    recurse endlessly while loading a transcoder (crash at start).
        //    RPG Maker XP games don't require files from their folder, so an
        //    ASCII-only path is used instead.
        try {
            String gp = gameDir.getAbsolutePath();
            boolean ascii = true;
            for (int i = 0; i < gp.length(); i++)
                if (gp.charAt(i) > 0x7E) { ascii = false; break; }
            if (!ascii && !conf.has("rubyLoadpath"))
                conf.put("rubyLoadpath", new JSONArray().put(AppPaths.runtime(ctx).getAbsolutePath()));
        } catch (Exception e) {
            Log.w(TAG, "rubyLoadpath", e);
        }

        // 6. Keyboard layout (USB/Bluetooth keyboards)
        try {
            conf.put("keyBindings", KeyLayout.toJson(ctx));
        } catch (Exception e) {
            Log.w(TAG, "keyBindings", e);
        }
    }

    /** Copies *.ttf/*.otf/*.ttc from the game's root into runtime/fonts_<id>/Fonts. */
    static File looseFonts(Context ctx, File gameDir, String gameId)
    {
        File[] files = gameDir.listFiles();
        if (files == null)
            return null;
        File pack = new File(AppPaths.runtime(ctx), "fonts_" + AppPaths.sanitizeName(gameId));
        File fonts = new File(pack, "Fonts");
        int n = 0;
        for (File src : files) {
            String name = src.getName().toLowerCase(java.util.Locale.ROOT);
            if (!src.isFile() || !(name.endsWith(".ttf") || name.endsWith(".otf") || name.endsWith(".ttc")))
                continue;
            File dst = new File(fonts, src.getName());
            if (!dst.isFile() || dst.length() != src.length()) {
                fonts.mkdirs();
                try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dst)) {
                    copy(in, out);
                } catch (Exception e) {
                    Log.w(TAG, "font " + src, e);
                    continue;
                }
            }
            n++;
        }
        return n > 0 ? pack : null;
    }

    static File soundFont(Context ctx)
    {
        String custom = ctx.getSharedPreferences("rmxp_player", Context.MODE_PRIVATE).getString("soundfont", null);
        if (custom != null && new File(custom).isFile())
            return new File(custom);
        File dir = new File(ctx.getFilesDir(), "soundfonts");
        dir.mkdirs();
        File out = new File(dir, "TimGM6mb.sf2");
        if (out.isFile() && out.length() > 1_000_000)
            return out;
        File tmp = new File(dir, "TimGM6mb.sf2.tmp");
        try (InputStream in = ctx.getAssets().open(SOUNDFONT_ASSET); OutputStream os = new FileOutputStream(tmp)) {
            copy(in, os);
        } catch (Exception e) {
            Log.w(TAG, "no bundled soundfont", e);
            tmp.delete();
            return null;
        }
        return tmp.renameTo(out) ? out : null;
    }

    static File extractAsset(Context ctx, String asset, String name, boolean keep)
    {
        File out = new File(AppPaths.runtime(ctx), name);
        if (keep && out.isFile())
            return out;
        try (InputStream in = ctx.getAssets().open(asset); OutputStream os = new FileOutputStream(out)) {
            copy(in, os);
            return out;
        } catch (Exception e) {
            Log.e(TAG, "Cannot extract " + asset, e);
            return null;
        }
    }

    static void copy(InputStream in, OutputStream out) throws java.io.IOException
    {
        byte[] buf = new byte[65536];
        int r;
        while ((r = in.read(buf)) > 0)
            out.write(buf, 0, r);
    }
}
