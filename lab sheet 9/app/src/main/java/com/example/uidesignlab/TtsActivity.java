
package com.example.uidesignlab;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class TtsActivity extends AppCompatActivity
        implements TextToSpeech.OnInitListener {

    private TextToSpeech tts;
    private EditText editSpeech;
    private Button btnSpeak;
    private TextView txtTtsStatus;
    private boolean ttsReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tts);

        editSpeech = findViewById(R.id.editSpeech);
        btnSpeak = findViewById(R.id.btnSpeak);
        Button btnStopSpeaking = findViewById(R.id.btnStopSpeaking);
        txtTtsStatus = findViewById(R.id.txtTtsStatus);

        btnSpeak.setEnabled(false);
        tts = new TextToSpeech(this, this);

        btnSpeak.setOnClickListener(v -> speak());

        btnStopSpeaking.setOnClickListener(v -> {
            if (tts != null) {
                tts.stop();
                txtTtsStatus.setText("Stopped");
            }
        });
    }

    @Override
    public void onInit(int status) {

        if (status != TextToSpeech.SUCCESS) {
            runOnUiThread(() ->
                    txtTtsStatus.setText(
                            "Text-to-Speech could not start."
                    ));
            return;
        }

        // Set speech speed and pitch
        tts.setSpeechRate(0.8f);
        tts.setPitch(1.2f);

        // Try Sinhala language first
        Locale sinhalaLocale = new Locale("si", "LK");

        int languageResult = tts.setLanguage(sinhalaLocale);

        if (languageResult == TextToSpeech.LANG_MISSING_DATA
                || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {

            // Sinhala voice is unavailable.
            // Try English as a fallback.
            Locale englishLocale = Locale.US;

            int englishResult = tts.setLanguage(englishLocale);

            if (englishResult == TextToSpeech.LANG_MISSING_DATA
                    || englishResult == TextToSpeech.LANG_NOT_SUPPORTED) {

                ttsReady = false;

                runOnUiThread(() -> {
                    txtTtsStatus.setText(
                            "Sinhala and English voice data are unavailable."
                    );
                    Toast.makeText(
                            this,
                            "Please install a supported TTS voice.",
                            Toast.LENGTH_LONG
                    ).show();
                });

                return;
            }

            runOnUiThread(() ->
                    txtTtsStatus.setText(
                            "Sinhala voice unavailable. Using English."
                    ));

        } else {
            runOnUiThread(() ->
                    txtTtsStatus.setText(
                            "Sinhala voice is available."
                    ));
        }

        tts.setOnUtteranceProgressListener(
                new UtteranceProgressListener() {

                    @Override
                    public void onStart(String utteranceId) {
                        runOnUiThread(() ->
                                txtTtsStatus.setText("Speaking..."));
                    }

                    @Override
                    public void onDone(String utteranceId) {
                        runOnUiThread(() ->
                                txtTtsStatus.setText("Done"));
                    }

                    @Override
                    public void onError(String utteranceId) {
                        runOnUiThread(() ->
                                txtTtsStatus.setText("Speech error"));
                    }
                });

        ttsReady = true;

        runOnUiThread(() -> {
            btnSpeak.setEnabled(true);

            if (txtTtsStatus.getText().toString().equals("Ready")) {
                txtTtsStatus.setText("Ready");
            }
        });
    }

    private void speak() {

        if (!ttsReady || tts == null) {
            return;
        }

        String message = editSpeech.getText().toString().trim();

        if (message.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please enter some text.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        tts.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "speech_001"
        );
    }

    @Override
    protected void onDestroy() {

        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }

        super.onDestroy();
    }
}
