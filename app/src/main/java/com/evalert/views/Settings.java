//package com.evalert.views;
//
//import android.os.Bundle;
//import android.widget.Button;
//import android.widget.SeekBar;
//import android.widget.TextView;
//
//import androidx.activity.EdgeToEdge;
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.core.graphics.Insets;
//import androidx.core.view.ViewCompat;
//import androidx.core.view.WindowInsetsCompat;
//
//import com.evalert.R;
//import com.evalert.controllers.DetectionController;
//
//public class Settings extends AppCompatActivity {
//
//    private SeekBar thresholdBar;
//    private TextView thresholdValue;
//    private Button saveBtn;
//
//    private DetectionController detectionController;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        EdgeToEdge.enable(this);
//        setContentView(R.layout.activity_settings);
//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
//            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
//            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
//            return insets;
//        });
//
//        detectionController = new DetectionController(this);
//
//        thresholdBar = findViewById(R.id.thresholdBar);
//        thresholdValue = findViewById(R.id.thresholdValue);
//        saveBtn = findViewById(R.id.btnSaveThreshold);
//
//        // Load current threshold
//        int currentThreshold = detectionController.getThreshold();
//        thresholdBar.setProgress(currentThreshold);
//        thresholdValue.setText("Threshold: " + currentThreshold);
//
//        thresholdBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
//            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
//                thresholdValue.setText("Threshold: " + progress);
//            }
//            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
//            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
//        });
//
//        saveBtn.setOnClickListener(v -> {
//            detectionController.setThreshold(thresholdBar.getProgress());
//            finish(); // close activity
//        });
//    }
//}