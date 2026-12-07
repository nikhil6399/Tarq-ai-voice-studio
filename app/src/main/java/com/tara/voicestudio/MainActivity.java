package com.tara.voicestudio;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import java.io.File;
import java.util.Locale;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener,
        NeuralVoiceEngine.Listener {
    private static final int BG = Color.rgb(8, 15, 31);
    private static final int PANEL = Color.rgb(17, 29, 51);
    private static final int CYAN = Color.rgb(45, 212, 220);
    private static final int WHITE = Color.rgb(238, 246, 255);
    private static final int MUTED = Color.rgb(157, 177, 199);

    private TextToSpeech tts;
    private NeuralVoiceEngine neuralVoice;
    private MediaPlayer mediaPlayer;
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

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(28));
        scroll.addView(page);

        page.addView(text("TARA", 14, CYAN, true));
        TextView heading = text("Voice Studio", 30, WHITE, true);
        LinearLayout.LayoutParams hp = params(-1, -2);
        hp.topMargin = dp(5);
        page.addView(heading, hp);
        page.addView(text("Create your own offline voice", 14, MUTED, false));

        TextView offline = text("●  NO API KEY  •  NO FIREBASE  •  ON-DEVICE AI", 11, CYAN, true);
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
        input.setText("नमस्ते! मैं TARA हूँ। मैं आपकी मदद के लिए हमेशा तैयार हूँ।");
        input.setTextSize(17);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setMinLines(4);
        input.setPadding(dp(12), dp(12), dp(12), dp(12));
        input.setBackgroundColor(Color.rgb(10, 20, 38));
        LinearLayout.LayoutParams ip = params(-1, -2);
        ip.topMargin = dp(12);
        card.addView(input, ip);

        card.addView(label("LANGUAGE"));
        language = new Spinner(this);
        String[] langs = {"Hindi (TARA Neural)", "English (Device voice)"};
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

        Button download = new Button(this);
        download.setText("⬇  Download Hindi Neural Voice (21 MB)");
        download.setAllCaps(false);
        download.setTextColor(WHITE);
        download.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(38, 55, 78)));
        LinearLayout.LayoutParams dp = params(-1, dp(52));
        dp.topMargin = dp(14);
        card.addView(download, dp);

        speakButton = new Button(this);
        speakButton.setText("▶   Generate Voice");
        speakButton.setTextColor(BG);
        speakButton.setTextSize(15);
        speakButton.setAllCaps(false);
        speakButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(CYAN));
        LinearLayout.LayoutParams bp = params(-1, dp(54));
        bp.topMargin = dp(10);
        card.addView(speakButton, bp);
        speakButton.setOnClickListener(v -> speak());
        download.setOnClickListener(v -> neuralVoice.downloadAndPrepare());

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
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;
            }
            setStatus("Playback stopped");
        });

        status = text("Preparing voice engines…", 13, MUTED, false);
        LinearLayout.LayoutParams sp = params(-1, -2);
        sp.topMargin = dp(18);
        page.addView(status, sp);

        TextView note = text("पहली बार Hindi voice model डाउनलोड करने के लिए इंटरनेट चाहिए। डाउनलोड पूरा होने के बाद TARA की Hindi आवाज़ फोन पर ही बनेगी और offline चलेगी। English अभी फोन की installed TTS voice इस्तेमाल करती है।", 12, MUTED, false);
        LinearLayout.LayoutParams np = params(-1, -2);
        np.topMargin = dp(16);
        page.addView(note, np);

        setContentView(scroll);
        neuralVoice = new NeuralVoiceEngine(this, this);
        tts = new TextToSpeech(this, this);
    }

    @Override
    public void onInit(int result) {
        if (result == TextToSpeech.SUCCESS) {
            ready = true;
            setStatus("Device voice ready. Hindi neural voice: download once below.");
        } else {
            ready = false;
            setStatus("Device fallback voice unavailable. Hindi model can still be downloaded.");
        }
    }

    private void speak() {
        String value = input.getText().toString().trim();
        if (value.isEmpty()) {
            input.setError("पहले कुछ टेक्स्ट लिखें");
            return;
        }
        float rate = 0.75f + (speed.getProgress() * 0.05f);
        if (language.getSelectedItemPosition() == 0) {
            if (neuralVoice != null && neuralVoice.isReady()) {
                neuralVoice.generate(value, rate);
            } else if (ready && tts != null) {
                Locale locale = new Locale("hi", "IN");
                if (tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) {
                    tts.setLanguage(locale);
                    tts.setSpeechRate(rate);
                    tts.setPitch(1.05f);
                    tts.speak(value, TextToSpeech.QUEUE_FLUSH, null, "tara-fallback");
                    setStatus("Hindi device voice चल रही है — neural voice के लिए model डाउनलोड करें");
                } else {
                    setStatus("Hindi voice model डाउनलोड करने के लिए नीचे वाला button दबाएँ");
                }
            } else {
                setStatus("Hindi neural voice model डाउनलोड करें");
            }
            return;
        }
        if (!ready || tts == null) {
            setStatus("Device speech engine तैयार नहीं है");
            return;
        }
        tts.setLanguage(Locale.US);
        tts.setSpeechRate(rate);
        tts.setPitch(1.0f);
        tts.speak(value, TextToSpeech.QUEUE_FLUSH, null, "tara-english");
        setStatus("Speaking with installed English device voice");
    }

    @Override
    public void onStatus(String message) {
        setStatus(message);
    }

    @Override
    public void onAudioReady(File file) {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
            }
            mediaPlayer = MediaPlayer.create(this, Uri.fromFile(file));
            if (mediaPlayer == null) {
                setStatus("Audio बन गई, लेकिन player शुरू नहीं हुआ");
                return;
            }
            mediaPlayer.setOnCompletionListener(player -> {
                player.release();
                if (mediaPlayer == player) mediaPlayer = null;
            });
            mediaPlayer.start();
        } catch (Exception e) {
            setStatus("Audio playback error: " + e.getMessage());
        }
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
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (neuralVoice != null) neuralVoice.close();
        super.onDestroy();
    }
}
