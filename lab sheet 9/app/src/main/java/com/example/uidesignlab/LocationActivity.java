
package com.example.uidesignlab;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class LocationActivity extends AppCompatActivity {

    private TextView txtLocation;
    private Button btnGetLocation;
    private Button btnStartUpdates;
    private Button btnStopUpdates;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location);

        // Connect XML views
        txtLocation = findViewById(R.id.txtLocation);

        btnGetLocation = findViewById(R.id.btnGetLocation);
        btnStartUpdates = findViewById(R.id.btnStartUpdates);
        btnStopUpdates = findViewById(R.id.btnStopUpdates);
    }
}
