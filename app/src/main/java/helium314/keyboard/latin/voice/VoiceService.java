// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.voice;

import android.app.Service;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import android.os.SystemClock;

import helium314.keyboard.latin.utils.Log;

import com.k2fsa.sherpa.onnx.OnlineRecognizer;
import com.k2fsa.sherpa.onnx.OnlineStream;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Turns sound into text with the files of {@link VoicePack}. {@link OfflineVoice} records and sends the sound through a pipe
 * (16 bit mono, 16 kHz), and closes it when the user is done. The sound is only in memory.
 * This runs in its own process, so the model doesn't take memory from the keyboard, and problems of the library can't stop it.
 */
public class VoiceService extends Service {
    // same numbers in OfflineVoice.kt of the keyboard
    static final int START = 1;   // data: "sound" pipe, replyTo
    static final int PARTIAL = 2; // data: "text"
    static final int SENTENCE = 3; // data: "text", empty after a long silence
    static final int FINISHED = 4;
    static final int FAILED = 5;

    private volatile Session session;

    private final Messenger messenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(final Message message) {
            if (message.what != START || message.replyTo == null) return;
            final Bundle data = message.getData();
            data.setClassLoader(ParcelFileDescriptor.class.getClassLoader());
            @SuppressWarnings("deprecation") final ParcelFileDescriptor sound = data.getParcelable("sound");
            if (sound == null) return;
            if (session != null) session.cancelled = true;
            session = new Session(sound, message.replyTo);
            session.start();
        }
    });

    @Override
    public IBinder onBind(final Intent intent) {
        return messenger.getBinder();
    }

    @Override
    public void onDestroy() {
        if (session != null) session.cancelled = true;
        super.onDestroy();
    }

    private final class Session extends Thread {
        private final ParcelFileDescriptor sound;
        private final Messenger client;
        private final ConcurrentLinkedQueue<float[]> received = new ConcurrentLinkedQueue<>();
        volatile boolean cancelled = false;

        Session(final ParcelFileDescriptor sound, final Messenger client) {
            super("recognition");
            this.sound = sound;
            this.client = client;
        }

        @Override
        public void run() {
            // reading is separate, so nothing is missed while the model is loading
            final Thread reader = new Thread(this::read, "reader");
            reader.start();
            OnlineStream stream = null;
            try {
                final long begin = SystemClock.elapsedRealtime();
                final OnlineRecognizer recognizer = VoiceEngine.INSTANCE.get(VoiceService.this);
                Log.i("VoiceService", "model loaded in " + (SystemClock.elapsedRealtime() - begin) + " ms");
                synchronized (VoiceEngine.INSTANCE) { // the previous session may still be finishing
                    stream = recognizer.createStream("");
                    String last = "";
                    while (!cancelled) {
                        final boolean ended = !reader.isAlive(); // needs to be checked before poll
                        final float[] samples = received.poll();
                        if (samples != null) {
                            stream.acceptWaveform(samples, VoiceEngine.SAMPLE_RATE);
                        } else if (ended) {
                            stream.acceptWaveform(new float[VoiceEngine.SAMPLE_RATE * 3 / 4], VoiceEngine.SAMPLE_RATE); // the model needs some silence at the end
                            stream.inputFinished();
                        } else {
                            sleep(20);
                            continue;
                        }
                        while (!cancelled && recognizer.isReady(stream)) recognizer.decode(stream);
                        final String text = recognizer.getResult(stream).getText().trim();
                        if (ended && samples == null) {
                            if (!text.isEmpty()) send(SENTENCE, text);
                            send(FINISHED, "");
                            break;
                        }
                        if (recognizer.isEndpoint(stream)) {
                            send(SENTENCE, text);
                            recognizer.reset(stream);
                            last = "";
                        } else if (!text.equals(last)) {
                            send(PARTIAL, text);
                            last = text;
                        }
                    }
                }
            } catch (Throwable e) { // also UnsatisfiedLinkError on unusual phones
                Log.e("VoiceService", "recognition failed", e);
                send(FAILED, "");
            } finally {
                cancelled = true;
                if (stream != null) stream.release();
            }
        }

        private void read() {
            try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(sound)) {
                final byte[] buffer = new byte[VoiceEngine.SAMPLE_RATE / 5]; // 0.1 seconds
                while (!cancelled) {
                    int count = 0;
                    while (count < buffer.length) {
                        final int n = in.read(buffer, count, buffer.length - count);
                        if (n < 0) break;
                        count += n;
                    }
                    final float[] samples = new float[count / 2];
                    for (int i = 0; i < samples.length; i++)
                        samples[i] = (short) ((buffer[2 * i] & 0xFF) | (buffer[2 * i + 1] << 8)) / 32768f;
                    if (samples.length > 0) received.add(samples);
                    if (count < buffer.length) return;
                }
            } catch (IOException e) {
                Log.i("VoiceService", "sound ended: " + e);
            }
        }

        private void send(final int what, final String text) {
            if (cancelled) return;
            final Message message = Message.obtain(null, what);
            final Bundle data = new Bundle();
            data.putString("text", text);
            message.setData(data);
            try {
                client.send(message);
            } catch (RemoteException e) { // the keyboard is gone
                cancelled = true;
            }
        }
    }
}
