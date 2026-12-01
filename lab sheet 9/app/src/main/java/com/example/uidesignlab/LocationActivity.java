
package com.example.uidesignlab;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.TextView;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.Locale;

public class LocationActivity extends AppCompatActivity {

    private static final String TAG = "LocationLab";

    private FusedLocationProviderClient fusedLocationClient;
    private TextView txtLocation;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;

    // Text-to-Speech variables
    private TextToSpeech tts;
    private boolean isTtsReady = false;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        boolean granted = hasLocationPermission();

                        if (granted) {
                            getLocation();
                        } else {
                            txtLocation.setText(
                                    getString(R.string.location_permission_denied)
                            );
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        txtLocation = findViewById(R.id.txtLocation);

        Button btnGetLocation = findViewById(R.id.btnGetLocation);
        Button btnStartUpdates = findViewById(R.id.btnStartUpdates);
        Button btnStopUpdates = findViewById(R.id.btnStopUpdates);

        // Initialize Text-to-Speech
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {

                int languageResult = tts.setLanguage(Locale.US);

                if (languageResult != TextToSpeech.LANG_MISSING_DATA
                        && languageResult != TextToSpeech.LANG_NOT_SUPPORTED) {

                    isTtsReady = true;
                    Log.d(TAG, "Text-to-Speech initialized successfully");

                } else {
                    isTtsReady = false;
                    Log.e(TAG, "English language is not supported");
                }

            } else {
                Log.e(TAG, "Text-to-Speech initialization failed");
            }
        });

        btnGetLocation.setOnClickListener(v -> {
            if (hasLocationPermission()) {
                getLocation();
            } else {
                permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            }
        });

        btnStartUpdates.setOnClickListener(v -> {
            if (hasLocationPermission()) {
                startUpdates();
            } else {
                permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            }
        });

        btnStopUpdates.setOnClickListener(v -> stopUpdates());
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void getLocation() {
        if (!hasLocationPermission()) {
            txtLocation.setText(
                    getString(R.string.location_permission_denied)
            );
            return;
        }

        txtLocation.setText("Getting location...");

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        showLocation(location);

                        // Speak coordinates
                        speakCoordinates(location);

                    } else {
                        requestFreshLocation();
                    }
                })
                .addOnFailureListener(this, error -> {
                    Log.e(TAG, "Could not get last location", error);
                    requestFreshLocation();
                });
    }

    @SuppressLint("MissingPermission")
    private void requestFreshLocation() {
        if (!hasLocationPermission()) {
            txtLocation.setText(
                    getString(R.string.location_permission_denied)
            );
            return;
        }

        CancellationTokenSource tokenSource =
                new CancellationTokenSource();

        fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                tokenSource.getToken()
        ).addOnSuccessListener(this, location -> {

            if (location != null) {
                showLocation(location);

                // Speak coordinates
                speakCoordinates(location);

            } else {
                txtLocation.setText(
                        getString(R.string.location_not_available)
                );
            }

        }).addOnFailureListener(this, error -> {
            Log.e(TAG, "Could not get current location", error);

            txtLocation.setText(
                    getString(R.string.location_not_available)
            );
        });
    }

    // Speak latitude and longitude
    private void speakCoordinates(Location location) {

        if (tts != null && isTtsReady) {

            String speech = String.format(
                    Locale.US,
                    "Your latitude is %.5f and your longitude is %.5f",
                    location.getLatitude(),
                    location.getLongitude()
            );

            tts.speak(
                    speech,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "location_coordinates"
            );

            Log.d(TAG, "Speaking coordinates: " + speech);
        }
    }


    private void showLocation(Location location) {

        // Create Colombo location
        Location colombo = new Location("manual");

        colombo.setLatitude(6.9271);
        colombo.setLongitude(79.8612);

        // Calculate distance in metres
        float distanceInMeters = location.distanceTo(colombo);

        // Convert metres into kilometres
        float distanceInKm = distanceInMeters / 1000;

        String result = String.format(
                Locale.US,
                "Lat: %.5f\nLon: %.5f\nAccuracy: %.0f m\nDistance to Colombo: %.2f km",
                location.getLatitude(),
                location.getLongitude(),
                location.getAccuracy(),
                distanceInKm
        );

        txtLocation.setText(result);

        Log.d(TAG, result.replace('\n', ' '));
    }


    @SuppressLint("MissingPermission")
    private void startUpdates() {
        if (!hasLocationPermission()) {
            txtLocation.setText(
                    getString(R.string.location_permission_denied)
            );
            return;
        }

        locationRequest = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 5000
        ).setMinUpdateIntervalMillis(2000).build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                Location location = result.getLastLocation();

                if (location != null) {
                    showLocation(location);
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
        );

        txtLocation.setText(
                getString(R.string.location_updates_started)
        );

        Log.d(TAG, "Location updates started");
    }

    private void stopUpdates() {
        if (locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
            locationCallback = null;

            Log.d(TAG, "Location updates stopped");
        }

        txtLocation.setText(
                getString(R.string.location_updates_stopped)
        );
    }

    @Override
    protected void onStop() {
        stopUpdates();
        super.onStop();
    }

    @Override
    protected void onDestroy() {

        // Release Text-to-Speech resources
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
            isTtsReady = false;
        }

        super.onDestroy();
    }
}
