package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.*;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private EditText editText;
    private SeekBar seekBarSpeed, seekBarPitch;
    private TextView txtSpeed, txtPitch;
    private Button btnSpeak, btnImport, btnStartRead, btnPauseRead, btnStopRead;
    private Spinner languageSpinner;

    private TextToSpeech tts;
    private float pitch = 1.0f;
    private float speed = 1.0f;

    private static final int IMPORT_FILE_REQUEST_CODE = 101;

    private String pdfText = "";
    private int currentReadPos = 0;
    private boolean isReadingPdf = false;
    private boolean isPaused = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, 1);
            }
        }

        editText = findViewById(R.id.editText);
        seekBarPitch = findViewById(R.id.seekBarPitch);
        seekBarSpeed = findViewById(R.id.seekBarSpeed);
        txtPitch = findViewById(R.id.txtPitch);
        txtSpeed = findViewById(R.id.txtSpeed);
        btnSpeak = findViewById(R.id.btnSpeak);
        btnImport = findViewById(R.id.btnImport);
        btnStartRead = findViewById(R.id.btnStartRead);
        btnPauseRead = findViewById(R.id.btnPauseRead);
        btnStopRead = findViewById(R.id.btnStopRead);
        languageSpinner = findViewById(R.id.languageSpinner);

        setupSpinner();
        setupSeekBars();

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int setResult = tts.setLanguage(Locale.US);
                if (setResult == TextToSpeech.LANG_MISSING_DATA || setResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(MainActivity.this, "Default language not supported!", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(MainActivity.this, "TTS Initialization failed", Toast.LENGTH_SHORT).show();
            }
        });

        btnSpeak.setOnClickListener(v -> speakText(editText.getText().toString().trim()));

        btnImport.setOnClickListener(v -> openFileSelector());

        btnStartRead.setOnClickListener(v -> {
            if (pdfText.isEmpty()) {
                Toast.makeText(MainActivity.this, "No PDF or text loaded", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!isReadingPdf) {
                currentReadPos = 0;
                isReadingPdf = true;
                isPaused = false;
                readPdfTextFromPosition();
            } else if (isPaused) {
                isPaused = false;
                readPdfTextFromPosition();
            }
        });

        btnPauseRead.setOnClickListener(v -> {
            if (isReadingPdf && !isPaused) {
                isPaused = true;
                if (tts.isSpeaking()) tts.stop();
            }
        });

        btnStopRead.setOnClickListener(v -> {
            if (isReadingPdf) {
                isReadingPdf = false;
                isPaused = false;
                currentReadPos = 0;
                if (tts.isSpeaking()) tts.stop();
            }
        });
    }

    private void speakText(String text) {
        if (text.isEmpty()) {
            Toast.makeText(MainActivity.this, "Please enter text to speak", Toast.LENGTH_SHORT).show();
            return;
        }
        tts.setPitch(pitch);
        tts.setSpeechRate(speed);
        int result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts1");
        if (result == TextToSpeech.ERROR) {
            Toast.makeText(MainActivity.this, "Error in text to speech!", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupSpinner() {
        String[] languages = {"English", "Hindi", "French", "German"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, languages);
        languageSpinner.setAdapter(adapter);

        languageSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, android.view.View view,
                                       int position, long id) {
                Locale locale;
                switch (languages[position]) {
                    case "Hindi":
                        locale = new Locale("hi", "IN");
                        break;
                    case "French":
                        locale = Locale.FRENCH;
                        break;
                    case "German":
                        locale = Locale.GERMAN;
                        break;
                    case "English":
                    default:
                        locale = Locale.US;
                        break;
                }
                int result = tts.setLanguage(locale);
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                        result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(MainActivity.this, "Selected language not supported", Toast.LENGTH_SHORT).show();
                }
            }

            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupSeekBars() {
        seekBarSpeed.setProgress(50);
        seekBarPitch.setProgress(50);

        seekBarSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                speed = Math.max(0.1f, progress / 50f);
                txtSpeed.setText("Speed: " + String.format("%.1f", speed));
                tts.setSpeechRate(speed);
            }

            public void onStartTrackingTouch(SeekBar seekBar) {}

            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        seekBarPitch.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                pitch = Math.max(0.1f, progress / 50f);
                txtPitch.setText("Pitch: " + String.format("%.1f", pitch));
                tts.setPitch(pitch);
            }

            public void onStartTrackingTouch(SeekBar seekBar) {}

            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void openFileSelector() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/plain", "application/pdf"});
        startActivityForResult(intent, IMPORT_FILE_REQUEST_CODE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == IMPORT_FILE_REQUEST_CODE && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null) return;

            String mimeType = getContentResolver().getType(uri);
            if (mimeType == null) {
                Toast.makeText(this, "Unknown file type", Toast.LENGTH_SHORT).show();
                return;
            }

            if ("application/pdf".equalsIgnoreCase(mimeType)) {
                new Thread(() -> {
                    String extractedText = extractTextFromPdf(uri);
                    runOnUiThread(() -> {
                        if (extractedText != null && !extractedText.isEmpty()) {
                            pdfText = extractedText;
                            editText.setText(pdfText);
                            Toast.makeText(MainActivity.this, "PDF loaded (placeholder text)", Toast.LENGTH_SHORT).show();
                        } else {
                            showAlert("PDF Import Failed", "Text extraction from PDF is not supported right now. Please use a .txt file instead.");
                        }
                    });
                }).start();

            } else if ("text/plain".equalsIgnoreCase(mimeType)) {
                new Thread(() -> {
                    String content = readTextFromUri(uri);
                    runOnUiThread(() -> {
                        editText.setText(content);
                        pdfText = content;
                    });
                }).start();

            } else {
                Toast.makeText(this, "Unsupported file type", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String extractTextFromPdf(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            if (inputStream == null) return "";

            return "[PDF Text extraction is not supported in this version. Please use a .txt file instead.]";

        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    private String readTextFromUri(Uri uri) {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(getContentResolver().openInputStream(uri)))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
        } catch (IOException e) {
            runOnUiThread(() -> Toast.makeText(this, "Failed to read file", Toast.LENGTH_SHORT).show());
            e.printStackTrace();
        }
        return builder.toString();
    }

    private void readPdfTextFromPosition() {
        if (!isReadingPdf || isPaused || currentReadPos >= pdfText.length()) {
            isReadingPdf = false;
            currentReadPos = 0;
            return;
        }

        int nextPeriod = pdfText.indexOf('.', currentReadPos);
        if (nextPeriod == -1) nextPeriod = pdfText.length() - 1;

        String sentence = pdfText.substring(currentReadPos, nextPeriod + 1).trim();
        currentReadPos = nextPeriod + 1;

        if (sentence.isEmpty()) {
            readPdfTextFromPosition();
            return;
        }

        tts.setPitch(pitch);
        tts.setSpeechRate(speed);

        tts.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "pdfSentence");

        tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
            @Override public void onStart(String utteranceId) {}

            @Override
            public void onDone(String utteranceId) {
                runOnUiThread(() -> {
                    if (!isPaused && isReadingPdf) {
                        readPdfTextFromPosition();
                    }
                });
            }

            @Override
            public void onError(String utteranceId) {
                isReadingPdf = false;
                currentReadPos = 0;
            }
        });
    }

    private void showAlert(String title, String message) {
        new AlertDialog.Builder(MainActivity.this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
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
