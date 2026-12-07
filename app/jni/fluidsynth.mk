# RMXP Player: FluidSynth (MIDI), built by the Makefile, loaded by mkxp-z
# at runtime with dlopen("libfluidsynth.so") (see src/audio/fluid-fun.cpp)
LOCAL_PATH := $(call my-dir)
LOCAL_BUILD_PATH := $(call my-dir)/build-$(TARGET_ARCH_ABI)

include $(CLEAR_VARS)

LOCAL_MODULE := fluidsynth

LOCAL_SRC_FILES := $(LOCAL_BUILD_PATH)/lib/libfluidsynth.so

include $(PREBUILT_SHARED_LIBRARY)
