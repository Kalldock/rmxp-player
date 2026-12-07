#!/usr/bin/env bash
# Baut die Linux-Version der Engine (gleicher mkxp-z-Code wie in der APK) für Tests.
set -euo pipefail
P=/home/claude/hosttest/prefix; S=/home/claude/hosttest/src; J=2
mkdir -p $P $S; cd $S
export PKG_CONFIG_PATH=$P/lib/pkgconfig:$P/lib64/pkgconfig:${PKG_CONFIG_PATH:-}
export CMAKE_PREFIX_PATH=$P
fetch(){ [ -d "$1" ] || git clone -q --depth 1 -b "$3" "$2" "$1"; }
cm(){ local d=$1; shift; cmake -S $d -B $d/b -DCMAKE_BUILD_TYPE=Release -DCMAKE_INSTALL_PREFIX=$P -DCMAKE_INSTALL_LIBDIR=lib -DCMAKE_POSITION_INDEPENDENT_CODE=ON "$@" >/dev/null && cmake --build $d/b -j$J >/dev/null && cmake --install $d/b >/dev/null; echo "ok $d"; }
fetch SDL https://github.com/libsdl-org/SDL release-2.32.10
[ -f $P/lib/pkgconfig/sdl2.pc ] || cm SDL -DSDL_TEST=OFF -DSDL_WAYLAND=OFF -DSDL_PULSEAUDIO=OFF -DSDL_PIPEWIRE=OFF -DSDL_ALSA=OFF
fetch ogg https://github.com/xiph/ogg v1.3.6;      [ -f $P/lib/pkgconfig/ogg.pc ] || cm ogg -DBUILD_SHARED_LIBS=ON
fetch vorbis https://github.com/xiph/vorbis v1.3.7; [ -f $P/lib/pkgconfig/vorbis.pc ] || cm vorbis -DBUILD_SHARED_LIBS=ON
fetch theora https://github.com/xiph/theora v1.1.1
if [ ! -f $P/lib/pkgconfig/theoradec.pc ]; then (cd theora && ./autogen.sh --prefix=$P --disable-examples --disable-encode --disable-oggtest --disable-vorbistest --disable-sdltest >/dev/null 2>&1 || ./configure --prefix=$P --disable-examples --disable-encode --disable-oggtest --disable-vorbistest --disable-sdltest >/dev/null; make -j$J >/dev/null && make install >/dev/null); echo ok theora; fi
fetch physfs https://github.com/icculus/physfs release-3.2.0; [ -f $P/lib/pkgconfig/physfs.pc ] || cm physfs -DPHYSFS_BUILD_TEST=OFF -DPHYSFS_BUILD_DOCS=OFF
[ -f $P/lib/pkgconfig/uchardet.pc ] || cm uchardet -DBUILD_BINARY=OFF -DBUILD_STATIC=OFF
fetch openal https://github.com/kcat/openal-soft 1.24.3; [ -f $P/lib/pkgconfig/openal.pc ] || cm openal -DALSOFT_EXAMPLES=OFF -DALSOFT_UTILS=OFF -DALSOFT_TESTS=OFF
fetch SDL_image https://github.com/libsdl-org/SDL_image release-2.8.12; [ -f $P/lib/pkgconfig/SDL2_image.pc ] || cm SDL_image -DSDL2IMAGE_VENDORED=OFF -DSDL2IMAGE_SAMPLES=OFF -DSDL2IMAGE_AVIF=OFF -DSDL2IMAGE_WEBP=OFF -DSDL2IMAGE_JXL=OFF -DSDL2IMAGE_TIF=OFF
fetch SDL_ttf https://github.com/libsdl-org/SDL_ttf release-2.24.0; [ -f $P/lib/pkgconfig/SDL2_ttf.pc ] || cm SDL_ttf -DSDL2TTF_VENDORED=OFF -DSDL2TTF_HARFBUZZ=OFF -DSDL2TTF_SAMPLES=OFF
fetch SDL_sound https://github.com/icculus/SDL_sound v2.0.6; [ -f $P/lib/pkgconfig/SDL2_sound.pc ] || cm SDL_sound -DSDLSOUND_BUILD_SHARED=ON -DSDLSOUND_BUILD_STATIC=OFF -DSDLSOUND_BUILD_TEST=OFF -DSDLSOUND_BUILD_DOCS=OFF
echo ALL-DEPS-DONE
