package com.evalert.views;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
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

    private Button startBtn, stopBtn, settingsBtn, playBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize UI
        statusText = findViewById(R.id.textStatus);
        startBtn = findViewById(R.id.btnStart);
        stopBtn = findViewById(R.id.btnStop);
        settingsBtn = findViewById(R.id.btnSettings);
        playBtn = findViewById(R.id.btnPlay);


        // Initialize audio controller after checking permission
        if (checkPermissions()) {
            audioController = new PhoneAudioController(this);
        } else {
            requestPermissions();
        }

        // Start listening
        startBtn.setOnClickListener(v -> {
            if (checkPermissions()) {
                audioController.startListening();
                statusText.setText("Status: Listening...");
            } else {
                requestPermissions();
            }
        });
        playBtn.setOnClickListener(v -> {
            audioController.playback();
        });

        // Stop listening
        stopBtn.setOnClickListener(v -> {
            if (audioController != null) {
                audioController.stopListening();
                statusText.setText("Status: Idle");
            }
        });

//        settingsBtn.setOnClickListener(v -> {
//            startActivity(new android.content.Intent(MainActivity.this, SettingsActivity.class));
//        });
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
                audioController = new PhoneAudioController(this);
            } else {
                Toast.makeText(this, "Permission denied! Cannot listen to audio.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Called by DetectionController when backend detects an EV
    public void showAlertFromController() {
        statusText.setText("Status: Emergency Vehicle Detected!");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (audioController != null) audioController.release();
    }
}
