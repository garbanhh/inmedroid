LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := puente
LOCAL_SRC_FILES := puente.c
LOCAL_CFLAGS := -O2 -Wall -Wextra -Werror
LOCAL_LDFLAGS := -Wl,-z,max-page-size=16384
LOCAL_LDLIBS := -llog -lGLESv3
include $(BUILD_SHARED_LIBRARY)
