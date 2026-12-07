package com.tara.voicestudio;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.Locale;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    private static final int BG = Color.rgb(8, 15, 31);
    private static final int PANEL = Color.rgb(17, 29, 51);
    private static final int CYAN = Color.rgb(45, 212, 220);
    private static final int WHITE = Color.rgb(238, 246, 255);
    private static final int MUTED = Color.rgb(157, 177, 199);

    private TextToSpeech tts;
    private EditText input;
    private Spinner language;
    private SeekBar speed;
    private TextView status;
    private Button speakButton;
    private boolean ready = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(28));
        scroll.addView(page);

        TextView brand = text("TARA", 14, CYAN, true);
        page.addView(brand);
        TextView heading = text("Voice Studio", 30, WHITE, true);
        LinearLayout.LayoutParams hp = params(-1, -2);
        hp.topMargin = dp(5);
        page.addView(heading, hp);
        TextView subtitle = text("Your personal voice workspace", 14, MUTED, false);
        page.addView(subtitle);

        TextView offline = text("●  NO API KEY  •  NO FIREBASE  •  DEVICE TTS", 11, CYAN, true);
        LinearLayout.LayoutParams op = params(-1, -2);
        op.topMargin = dp(22);
        page.addView(offline, op);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(17), dp(17), dp(17));
        card.setBackgroundColor(PANEL);
        LinearLayout.LayoutParams cp = params(-1, -2);
        cp.topMargin = dp(20);
        page.addView(card, cp);

        card.addView(text("TEXT TO SPEECH", 12, CYAN, true));
        input = new EditText(this);
        input.setTextColor(WHITE);
        input.setHintTextColor(MUTED);
        input.setHint("यहाँ अपना टेक्स्ट लिखें…");
        input.setTextSize(17);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setMinLines(5);
        input.setPadding(dp(12), dp(12), dp(12), dp(12));
        input.setBackgroundColor(Color.rgb(10, 20, 38));
        LinearLayout.LayoutParams ip = params(-1, -2);
        ip.topMargin = dp(12);
        card.addView(input, ip);

        card.addView(label("LANGUAGE"));
        language = new Spinner(this);
        String[] langs = {"Hindi", "English"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, langs);
        language.setAdapter(adapter);
        card.addView(language, params(-1, dp(48)));

        card.addView(label("SPEAKING SPEED"));
        speed = new SeekBar(this);
        speed.setMax(15);
        speed.setProgress(5);
        speed.setProgressTintList(android.content.res.ColorStateList.valueOf(CYAN));
        speed.setThumbTintList(android.content.res.ColorStateList.valueOf(CYAN));
        card.addView(speed, params(-1, dp(42)));

        speakButton = new Button(this);
        speakButton.setText("▶   Generate Voice");
        speakButton.setTextColor(BG);
        speakButton.setTextSize(15);
        speakButton.setAllCaps(false);
        speakButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(CYAN));
        LinearLayout.LayoutParams bp = params(-1, dp(54));
        bp.topMargin = dp(16);
        card.addView(speakButton, bp);
        speakButton.setOnClickListener(v -> speak());

        Button stop = new Button(this);
        stop.setText("Stop");
        stop.setAllCaps(false);
        stop.setTextColor(WHITE);
        stop.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(38, 55, 78)));
        LinearLayout.LayoutParams stp = params(-1, dp(48));
        stp.topMargin = dp(8);
        card.addView(stop, stp);
        stop.setOnClickListener(v -> {
            if (tts != null) tts.stop();
            setStatus("Playback stopped");
        });

        status = text("Starting device speech engine…", 13, MUTED, false);
        LinearLayout.LayoutParams sp = params(-1, -2);
        sp.topMargin = dp(18);
        page.addView(status, sp);

        TextView note = text("This first build uses your Android device's installed text-to-speech voice. For offline use, download the Hindi/English voice data in Android Text-to-speech settings. A separate natural-sounding TARA voice model is a later development step.", 12, MUTED, false);
        LinearLayout.LayoutParams np = params(-1, -2);
        np.topMargin = dp(16);
        page.addView(note, np);

        setContentView(scroll);
        tts = new TextToSpeech(this, this);
    }

    @Override
    public void onInit(int result) {
        if (result == TextToSpeech.SUCCESS) {
            ready = true;
            setStatus("Device speech engine ready");
            speakButton.setEnabled(true);
        } else {
            setStatus("Speech engine unavailable. Check Android TTS settings.");
            speakButton.setEnabled(false);
        }
    }

    private void speak() {
        if (!ready || tts == null) {
            setStatus("Speech engine is not ready yet");
            return;
        }
        String value = input.getText().toString().trim();
        if (value.isEmpty()) {
            input.setError("पहले कुछ टेक्स्ट लिखें");
            return;
        }
        Locale locale = language.getSelectedItemPosition() == 0
                ? new Locale("hi", "IN") : Locale.US;
        int availability = tts.isLanguageAvailable(locale);
        if (availability < TextToSpeech.LANG_AVAILABLE) {
            setStatus("Selected language voice is not installed. Add it in Android TTS settings.");
            return;
        }
        tts.setLanguage(locale);
        tts.setSpeechRate(0.75f + (speed.getProgress() * 0.05f));
        tts.setPitch(1.05f);
        tts.speak(value, TextToSpeech.QUEUE_FLUSH, null, "tara-utterance");
        setStatus("Speaking with the installed " +
                (language.getSelectedItemPosition() == 0 ? "Hindi" : "English") + " device voice");
    }

    private void setStatus(String value) {
        if (status != null) status.setText(value);
    }

    private TextView label(String value) {
        TextView v = text(value, 11, MUTED, true);
        LinearLayout.LayoutParams p = params(-1, -2);
        p.topMargin = dp(15);
        v.setLayoutParams(p);
        return v;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
