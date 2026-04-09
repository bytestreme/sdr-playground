package io.bytestreme.sdrplayground.sdr.nativesdr;

import org.bytedeco.javacpp.*;
import org.bytedeco.javacpp.annotation.*;

@Platform(
        includepath = {"/opt/homebrew/include/"},
        linkpath = {"/opt/homebrew/lib/"},
        include = {"rtl-sdr.h"},
        link = {"rtlsdr"}
)
public class RtlSdr {

    private static volatile boolean loaded = false;

    public static synchronized void loadNative() {
        if (!loaded) {
            Loader.load(RtlSdr.class);
            loaded = true;
        }
    }

    // Opaque device pointer
    @Opaque
    public static class rtlsdr_dev_t extends Pointer {
        public rtlsdr_dev_t() {
            super((Pointer) null);
        }

        public rtlsdr_dev_t(Pointer p) {
            super(p);
        }
    }

    // Async callback: void(*)(unsigned char *buf, uint32_t len, void *ctx)
    public static class rtlsdr_read_async_cb_t extends FunctionPointer {
        static {
            Loader.load();
        }

        protected rtlsdr_read_async_cb_t() {
            allocate();
        }

        private native void allocate();

        public native void call(@Cast("unsigned char*") BytePointer buf,
                                @Cast("uint32_t") int len,
                                Pointer ctx);
    }

    public static native @Cast("uint32_t") int rtlsdr_get_device_count();

    public static native String rtlsdr_get_device_name(@Cast("uint32_t") int index);

    public static native int rtlsdr_open(@ByPtrPtr rtlsdr_dev_t dev, @Cast("uint32_t") int index);

    public static native int rtlsdr_close(rtlsdr_dev_t dev);

    public static native int rtlsdr_set_center_freq(rtlsdr_dev_t dev, @Cast("uint32_t") int freq);

    public static native @Cast("uint32_t") int rtlsdr_get_center_freq(rtlsdr_dev_t dev);

    public static native int rtlsdr_set_sample_rate(rtlsdr_dev_t dev, @Cast("uint32_t") int rate);

    public static native @Cast("uint32_t") int rtlsdr_get_sample_rate(rtlsdr_dev_t dev);

    public static native int rtlsdr_set_tuner_gain_mode(rtlsdr_dev_t dev, int manual);

    public static native int rtlsdr_set_tuner_gain(rtlsdr_dev_t dev, int gain);

    public static native int rtlsdr_get_tuner_gain(rtlsdr_dev_t dev);

    public static native int rtlsdr_set_agc_mode(rtlsdr_dev_t dev, int on);

    public static native int rtlsdr_reset_buffer(rtlsdr_dev_t dev);

    public static native int rtlsdr_read_sync(rtlsdr_dev_t dev, @Cast("void*") BytePointer buf,
                                              int len, IntPointer n_read);

    public static native int rtlsdr_read_async(rtlsdr_dev_t dev,
                                               rtlsdr_read_async_cb_t cb,
                                               Pointer ctx,
                                               @Cast("uint32_t") int buf_num,
                                               @Cast("uint32_t") int buf_len);

    public static native int rtlsdr_cancel_async(rtlsdr_dev_t dev);

    public static native int rtlsdr_set_bias_tee(rtlsdr_dev_t dev, int on);
}
