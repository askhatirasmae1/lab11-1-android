package projet.fst.ma.localisationsmartphone;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.LocationProvider;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private double latitude;
    private double longitude;
    private double altitude;
    private float accuracy;

    private RequestQueue requestQueue;
    private TextView tvInfo;
    private LocationManager locationManager;

    private static final int REQUEST_CODE_PERMISSIONS = 1;

    private String insertUrl = "http://192.168.56.1/localisation/createPosition.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvInfo = findViewById(R.id.tvInfo);
        requestQueue = Volley.newRequestQueue(getApplicationContext());

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        if (!hasPermissions()) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.READ_PHONE_STATE
                    },
                    REQUEST_CODE_PERMISSIONS
            );
        } else {
            startLocationUpdates();
        }
    }

    private boolean hasPermissions() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;
    }

    private void startLocationUpdates() {

        if (!hasPermissions()) {
            return;
        }

        try {
            locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    60000,
                    150,
                    locationListener
            );

            locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    60000,
                    150,
                    locationListener
            );

            Toast.makeText(this, "Localisation démarrée", Toast.LENGTH_SHORT).show();

        } catch (SecurityException e) {
            Toast.makeText(this, "Permission localisation manquante", Toast.LENGTH_SHORT).show();
        }
    }

    private final LocationListener locationListener = new LocationListener() {

        @Override
        public void onLocationChanged(@NonNull Location location) {

            latitude = location.getLatitude();
            longitude = location.getLongitude();
            altitude = location.getAltitude();
            accuracy = location.getAccuracy();

            String msg = "Latitude : " + latitude
                    + "\nLongitude : " + longitude
                    + "\nAltitude : " + altitude
                    + "\nPrécision : " + accuracy + " m";

            tvInfo.setText(msg);

            Toast.makeText(
                    getApplicationContext(),
                    msg,
                    Toast.LENGTH_LONG
            ).show();

            addPosition(latitude, longitude);
        }

        @Override
        public void onProviderEnabled(@NonNull String provider) {
            Toast.makeText(
                    getApplicationContext(),
                    "Provider activé : " + provider,
                    Toast.LENGTH_SHORT
            ).show();
        }

        @Override
        public void onProviderDisabled(@NonNull String provider) {
            Toast.makeText(
                    getApplicationContext(),
                    "Provider désactivé : " + provider,
                    Toast.LENGTH_SHORT
            ).show();
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {

            String newStatus = "";

            switch (status) {
                case LocationProvider.OUT_OF_SERVICE:
                    newStatus = "OUT_OF_SERVICE";
                    break;

                case LocationProvider.TEMPORARILY_UNAVAILABLE:
                    newStatus = "TEMPORARILY_UNAVAILABLE";
                    break;

                case LocationProvider.AVAILABLE:
                    newStatus = "AVAILABLE";
                    break;
            }

            Toast.makeText(
                    getApplicationContext(),
                    "Statut du provider " + provider + " : " + newStatus,
                    Toast.LENGTH_SHORT
            ).show();
        }
    };

    private void addPosition(final double lat, final double lon) {

        StringRequest request = new StringRequest(
                Request.Method.POST,
                insertUrl,
                response -> Toast.makeText(
                        getApplicationContext(),
                        response,
                        Toast.LENGTH_SHORT
                ).show(),

                error -> Toast.makeText(
                        getApplicationContext(),
                        "Erreur lors de l'envoi : " + error.toString(),
                        Toast.LENGTH_LONG
                ).show()
        ) {
            @Override
            protected Map<String, String> getParams() throws AuthFailureError {

                HashMap<String, String> params = new HashMap<>();

                SimpleDateFormat sdf = new SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss",
                        Locale.getDefault()
                );

                String datePosition = sdf.format(new Date());

                String androidId = Settings.Secure.getString(
                        getContentResolver(),
                        Settings.Secure.ANDROID_ID
                );

                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lon));
                params.put("date_position", datePosition);
                params.put("imei", androidId);

                return params;
            }
        };

        requestQueue.add(request);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CODE_PERMISSIONS) {

            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                Toast.makeText(
                        this,
                        "Permissions accordées",
                        Toast.LENGTH_SHORT
                ).show();

                startLocationUpdates();

            } else {
                Toast.makeText(
                        this,
                        "Permissions refusées",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }
}