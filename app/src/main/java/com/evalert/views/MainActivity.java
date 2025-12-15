package com.evalert.views;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.RingtoneManager;
import android.os.Bundle;
import android.util.Log;
import android.transition.TransitionManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;
import android.content.Context;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Vibrator;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.evalert.R;
import com.evalert.api.WsClient;
import com.evalert.controllers.AudioPlaybackController;
import com.evalert.controllers.PhoneAudioController;
import com.evalert.controllers.DetectionController;

import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {
    private static final int REQUEST_RECORD_AUDIO = 101;
    private Ringtone ringtone;
    private Vibrator vibrator;

    private PhoneAudioController audioController;
    private DetectionController detectionController;
    private WsClient wsClient;
    private boolean alarmActive = false;

    private TextView statusText;

    private Button listenToggleBtn, playBtn, btnPause, btnStop;
    private LinearLayout recordingControlsLayout;
    private ViewGroup mainLayout;

    private enum RecordingState {
        IDLE, RECORDING, PAUSED
    }
    private RecordingState currentState = RecordingState.IDLE;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        mainLayout = findViewById(R.id.main);

        ViewCompat.setOnApplyWindowInsetsListener(mainLayout, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        wsClient = new WsClient("ws://192.168.68.121:8000/ws");

        wsClient.connect(new WsClient.Listener() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Websocket connected!!", Toast.LENGTH_SHORT).show();
                    statusText.setText("Status: Connected");
                });
            }

            @Override
            public void onDisconnected() {
                runOnUiThread(() -> statusText.setText("Status: Disconnected"));
            }

            @Override
            public void onMessage(String text) {
                try {
                    JSONObject obj = new JSONObject(text);
                    String type = obj.optString("type", "NO_DETECTION");

                    if (type.equals("EV_DETECTED") && !alarmActive) {
                        Log.d("Websocket Success", "EV Detected!");
                        alarmActive = true;
                        runOnUiThread(() -> showAlertFromController());
                    }

                } catch (JSONException e) {
                    Log.e("Websocket Error", "Invalid JSON: " + text);
                }
            }


            @Override
            public void onError(Throwable t) {
                Log.e("Websocket Error", "WS connection failed", t);
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, t.getMessage(), Toast.LENGTH_SHORT).show();
                    statusText.setText("Status: WS Error");
                });
            }
        });

        detectionController = new DetectionController(wsClient);
        AudioPlaybackController playbackController = new AudioPlaybackController();


        statusText = findViewById(R.id.textStatus);
        listenToggleBtn = findViewById(R.id.btnListenToggle);
        playBtn = findViewById(R.id.btnPlay);
        recordingControlsLayout = findViewById(R.id.recordingControlsLayout);
        btnPause = findViewById(R.id.btnPause);
        btnStop = findViewById(R.id.btnStop);

        if (checkPermissions()) {
            audioController = new PhoneAudioController(this,true, frame -> {
                detectionController.sendFrame(frame);
            });
        } else {
            requestPermissions();
        }

        listenToggleBtn.setOnClickListener(v -> {
            if (audioController == null) {
                Toast.makeText(this, "Audio controller not ready. Grant permission.", Toast.LENGTH_SHORT).show();
                requestPermissions();
                return;
            }

            if (currentState == RecordingState.IDLE) {
                // START RECORDING
                audioController.clearRecordedData();
                audioController.startListening();
                setCurrentState(RecordingState.RECORDING);

            } else if (currentState == RecordingState.PAUSED) {
                // RESUME RECORDING
                audioController.resumeListening();
                setCurrentState(RecordingState.RECORDING);
            }
        });

        btnPause.setOnClickListener(v -> {
            if (currentState == RecordingState.RECORDING) {
                audioController.pauseListening();
                setCurrentState(RecordingState.PAUSED);
            }
        });

        btnStop.setOnClickListener(v -> {
            if (audioController != null && currentState != RecordingState.IDLE) {
                audioController.stopListening();
                setCurrentState(RecordingState.IDLE);
            }
        });

        // --- PLAY BUTTON ---
        playBtn.setOnClickListener(v -> {
            byte[] audio = audioController.getPlaybackSnapshot();
            playbackController.play(audio);
            if (audioController == null) return;

            if (currentState != RecordingState.IDLE) {
                Toast.makeText(this, "Stop recording first to play.", Toast.LENGTH_SHORT).show();
                return;
            }

            audioController.playback();
            if (audioController.getIsPlaying()) {
                playBtn.setText("Stop Playback");
            } else {
                playBtn.setText("Play Recording");
            }
        });
    }

    private void setCurrentState(RecordingState newState) {
        currentState = newState;
        updateUiForState(newState);
    }

    private void updateUiForState(RecordingState state) {
        TransitionManager.beginDelayedTransition(mainLayout);

        switch (state) {
            case IDLE:
                statusText.setText("Status: Idle");
                listenToggleBtn.setText("Start Listening");
                listenToggleBtn.setVisibility(View.VISIBLE);
                recordingControlsLayout.setVisibility(View.GONE);
                playBtn.setVisibility(View.VISIBLE);
                playBtn.setText("Play Recording");
                break;

            case RECORDING:
                statusText.setText("Status: Recording...");
                listenToggleBtn.setVisibility(View.GONE);
                recordingControlsLayout.setVisibility(View.VISIBLE);
                playBtn.setVisibility(View.GONE);
                btnPause.setText("Pause");
                break;

            case PAUSED:
                statusText.setText("Status: Recording Paused.");
                recordingControlsLayout.setVisibility(View.GONE);
                listenToggleBtn.setText("Resume Listening");
                listenToggleBtn.setVisibility(View.VISIBLE);
                playBtn.setVisibility(View.GONE);
                break;
        }
    }

    private boolean checkPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermissions() {
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                REQUEST_RECORD_AUDIO
        );
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permission granted!", Toast.LENGTH_SHORT).show();
                audioController = new PhoneAudioController(this, true, frame -> {
                    detectionController.sendFrame(frame);
                });
                Toast.makeText(this, "Permission granted! Initializing audio.", Toast.LENGTH_SHORT).show();

                // If permission is granted after a button click attempt, resume the action
                if (currentState == RecordingState.IDLE) {
                    audioController.clearRecordedData();
                    audioController.startListening();
                    setCurrentState(RecordingState.RECORDING);
                }
            } else {
                Toast.makeText(this, "Permission denied! Cannot listen to audio.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Called by DetectionController when backend detects an EV
    public void showAlertFromController() {
        // Play default alarm sound
        Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarmUri == null) {
            alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }
        ringtone = RingtoneManager.getRingtone(getApplicationContext(), alarmUri);
        ringtone.play();

        // Start vibration
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        long[] pattern = {0, 500, 500}; // delay, vibrate, pause
        vibrator.vibrate(pattern, 0); // 0 = repeat indefinitely

        // Show an alert dialog with a dismiss button
        runOnUiThread(() -> {
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Emergency Vehicle Detected!")
                    .setMessage("An EV has been detected nearby. Stop the alarm when safe.")
                    .setCancelable(false)
                    .setPositiveButton("Stop Alarm", (dialog, which) -> stopAlarm())
                    .show();
        });

        // Update UI text
        statusText.setText("Status: Emergency Vehicle Detected!");
    }

    // Call this to stop alarm/vibration
    private void stopAlarm() {
        if (ringtone != null && ringtone.isPlaying()) {
            ringtone.stop();
            ringtone = null;
        }

        if (vibrator != null) {
            vibrator.cancel();
            vibrator = null;
        }

        alarmActive = false;
        statusText.setText("Status: Idle");
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (audioController != null) audioController.release();
    }
}
