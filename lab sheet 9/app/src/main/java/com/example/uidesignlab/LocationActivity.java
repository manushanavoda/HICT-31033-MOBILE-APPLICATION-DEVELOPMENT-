
package com.example.uidesignlab;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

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

    private TextView txtLocation;
    private Button btnGetLocation;
    private Button btnStartUpdates;
    private Button btnStopUpdates;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private static final int ACTION_GET = 1;
    private static final int ACTION_START = 2;

    private int pendingAction = 0;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {

                        boolean granted =
                                Boolean.TRUE.equals(result.get(
                                        Manifest.permission.ACCESS_FINE_LOCATION))
                                        || Boolean.TRUE.equals(result.get(
                                        Manifest.permission.ACCESS_COARSE_LOCATION));

                        if (granted) {
                            performPendingAction();
                        } else {
                            Toast.makeText(this,
                                    "Location permission denied",
                                    Toast.LENGTH_SHORT).show();
                        }

                        pendingAction = 0;
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location);

        txtLocation = findViewById(R.id.txtLocation);
        btnGetLocation = findViewById(R.id.btnGetLocation);
        btnStartUpdates = findViewById(R.id.btnStartUpdates);
        btnStopUpdates = findViewById(R.id.btnStopUpdates);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        createLocationCallback();

        btnGetLocation.setOnClickListener(v -> {
            pendingAction = ACTION_GET;
            checkLocationPermission();
        });

        btnStartUpdates.setOnClickListener(v -> {
            pendingAction = ACTION_START;
            checkLocationPermission();
        });

        btnStopUpdates.setOnClickListener(v -> stopLocationUpdates());
    }

    private void checkLocationPermission() {

        boolean fineLocation = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        boolean coarseLocation = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;

        if (fineLocation || coarseLocation) {
            performPendingAction();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void performPendingAction() {

        if (pendingAction == ACTION_GET) {
            getMyLocation();
        } else if (pendingAction == ACTION_START) {
            startLocationUpdates();
        }
    }

    private boolean hasLocationPermission() {

        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void getMyLocation() {

        if (!hasLocationPermission()) {
            return;
        }

        txtLocation.setText("Getting location...");

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {

                    if (location != null) {
                        displayLocation(location);
                    } else {

                        CancellationTokenSource tokenSource =
                                new CancellationTokenSource();

                        fusedLocationClient.getCurrentLocation(
                                Priority.PRIORITY_HIGH_ACCURACY,
                                tokenSource.getToken()
                        ).addOnSuccessListener(currentLocation -> {

                            if (currentLocation != null) {
                                displayLocation(currentLocation);
                            } else {
                                txtLocation.setText(
                                        "Location unavailable. Please try again."
                                );
                            }

                        }).addOnFailureListener(e ->
                                txtLocation.setText(
                                        "Error: " + e.getMessage()
                                ));
                    }

                }).addOnFailureListener(e ->
                        txtLocation.setText("Error: " + e.getMessage()));
    }

    private void createLocationCallback() {

        locationCallback = new LocationCallback() {

            @Override
            public void onLocationResult(LocationResult locationResult) {
                super.onLocationResult(locationResult);

                if (locationResult == null) {
                    return;
                }

                Location location = locationResult.getLastLocation();

                if (location != null) {
                    displayLocation(location);
                }
            }
        };
    }

    private void startLocationUpdates() {

        if (!hasLocationPermission()) {
            return;
        }

        LocationRequest locationRequest =
                new LocationRequest.Builder(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        5000
                )
                        .setMinUpdateIntervalMillis(2000)
                        .build();

        fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
        ).addOnSuccessListener(unused ->
                txtLocation.setText("Live location updates started.")
        ).addOnFailureListener(e ->
                txtLocation.setText("Error: " + e.getMessage())
        );
    }

    private void stopLocationUpdates() {

        if (fusedLocationClient != null && locationCallback != null) {

            fusedLocationClient.removeLocationUpdates(locationCallback);

            txtLocation.setText("Location updates stopped.");

            Toast.makeText(this,
                    "Location updates stopped",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void displayLocation(Location location) {

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        String locationText = String.format(
                Locale.US,
                "Latitude: %.6f\nLongitude: %.6f\nAccuracy: %.2f meters",
                latitude,
                longitude,
                location.getAccuracy()
        );

        txtLocation.setText(locationText);
    }

    @Override
    protected void onStop() {
        super.onStop();

        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }
}
