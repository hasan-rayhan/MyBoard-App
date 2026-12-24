package com.example.testchat;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.*;

public class ChatActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        TextView messages = new TextView(this);
        StringBuilder text = new StringBuilder();
        for (int i = 1; i <= 30; i++) text.append("Message ").append(i).append("\n");
        messages.setText(text);
        messages.setTextSize(18);
        scroll.addView(messages);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        EditText field = new EditText(this);
        field.setHint("Message");
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        bar.addView(field, new LinearLayout.LayoutParams(0, -2, 1));
        Button send = new Button(this);
        send.setText("Send");
        bar.addView(send);
        root.addView(bar);
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                Log.i("TESTCHAT", "ime " + insets.getInsets(WindowInsets.Type.ime()) + " bars " + insets.getInsets(WindowInsets.Type.systemBars()));
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return WindowInsets.CONSUMED;
            });
            if (getApplicationInfo().targetSdkVersion >= 35) getWindow().setDecorFitsSystemWindows(false);
        }
        root.addOnLayoutChangeListener((v, l, t, r, bo, ol, ot, or, ob) -> v.post(() -> {
            int[] p = new int[2]; bar.getLocationOnScreen(p);
            Log.i("TESTCHAT", "BAR y=" + p[1] + ".." + (p[1] + bar.getHeight()));
        }));
        setContentView(root);
        field.requestFocus();
        if (getIntent().hasExtra("speech")) speech();
    }

    /** sends a recorded sentence to the offline speech recognition */
    private void speech() {
        try {
            android.os.ParcelFileDescriptor[] pipe = android.os.ParcelFileDescriptor.createPipe();
            new Thread(() -> {
                try (java.io.InputStream in = getAssets().open("sample.wav"); java.io.OutputStream out = new android.os.ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])) {
                    in.skip(44);
                    byte[] buffer = new byte[3200];
                    for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
                } catch (Exception e) { Log.i("TESTCHAT", "SPEECH " + e); }
            }).start();
            android.os.Messenger answers = new android.os.Messenger(new android.os.Handler(getMainLooper(), m -> {
                Log.i("TESTCHAT", "SPEECH " + m.what + " " + m.getData().getString("text"));
                return true;
            }));
            bindService(new android.content.Intent().setClassName("com.hasanrayhan.myboard", "helium314.keyboard.latin.voice.VoiceService"), new android.content.ServiceConnection() {
                public void onServiceConnected(android.content.ComponentName name, android.os.IBinder binder) {
                    android.os.Message m = android.os.Message.obtain(null, 1);
                    Bundle data = new Bundle();
                    data.putParcelable("sound", pipe[0]);
                    m.setData(data);
                    m.replyTo = answers;
                    try { new android.os.Messenger(binder).send(m); } catch (Exception e) { Log.i("TESTCHAT", "SPEECH " + e); }
                }
                public void onServiceDisconnected(android.content.ComponentName name) { Log.i("TESTCHAT", "SPEECH disconnected"); }
            }, BIND_AUTO_CREATE);
        } catch (Exception e) { Log.i("TESTCHAT", "SPEECH " + e); }
    }
}
