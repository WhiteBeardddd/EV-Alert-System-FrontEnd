package com.evalert.views;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.transition.TransitionManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.evalert.R;
import com.evalert.controllers.PhoneAudioController;
import com.evalert.controllers.DetectionController;

public class MainActivity extends AppCompatActivity {
    private static final int REQUEST_RECORD_AUDIO = 101;
    private PhoneAudioController audioController;
    private DetectionController detectionController;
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

        statusText = findViewById(R.id.textStatus);
        listenToggleBtn = findViewById(R.id.btnListenToggle);
        playBtn = findViewById(R.id.btnPlay);
        recordingControlsLayout = findViewById(R.id.recordingControlsLayout);
        btnPause = findViewById(R.id.btnPause);
        btnStop = findViewById(R.id.btnStop);

        if (checkPermissions()) {
            audioController = new PhoneAudioController(this);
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
                Toast.makeText(this, "Permission granted! Initializing audio.", Toast.LENGTH_SHORT).show();

                if (audioController == null) {
                    audioController = new PhoneAudioController(this);
                }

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

    public void showAlertFromController() {
        statusText.setText("Status: Emergency Vehicle Detected!");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (audioController != null) audioController.release();
    }
}