package com.evalert.views;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.RingtoneManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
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


        // Initialize UI
        statusText = findViewById(R.id.textStatus);
        startBtn = findViewById(R.id.btnStart);
        stopBtn = findViewById(R.id.btnStop);
        settingsBtn = findViewById(R.id.btnSettings);
        playBtn = findViewById(R.id.btnPlay);


        // Initialize audio controller after checking permission
        if (checkPermissions()) {
            audioController = new PhoneAudioController(this,true, frame -> {
                detectionController.sendFrame(frame);
            });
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
            byte[] audio = audioController.getPlaybackSnapshot();
            playbackController.play(audio);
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
                audioController = new PhoneAudioController(this, true, frame -> {
                    detectionController.sendFrame(frame);
                });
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
