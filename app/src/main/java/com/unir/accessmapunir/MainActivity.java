package com.unir.accessmapunir;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.MarkerOptions;
import com.unir.accessmapunir.model.Ponto;
import com.unir.accessmapunir.util.Permissoes;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private ImageButton btnLoc, btnBussola, btnHome, btnFiltro;
    private MapsFragment mapsFragment;
    private String[] permissoes = new String[] {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};

    private TextView txtBussola;
    private Sensor bussola, acelerometro;
    private SensorManager sensorManager;
    private SensorEventListener sensorEventListener;
    private float[] dadosAcelerometro = new float[3];
    private float[] dadosMagnetometro = new float[3];
    private float[] matrizRotacao = new float[9];
    private float[] orientacao = new float[3];
    private boolean bussolaAtivada = false;
    private boolean sensores = true;

    private String[] categorias = {
            "Todos",
            "Obstáculo",
            "Rampa",
            "Elevador"
    };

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

        mapsFragment = (MapsFragment) getSupportFragmentManager()
                .findFragmentById(R.id.fragmentContainerView);
        btnLoc = findViewById(R.id.btnLoc);
        btnLoc.setOnClickListener(v -> {
            boolean permissao = Permissoes.validarPermissoes(permissoes, this, 1)? true : false;
            if (permissao)
                mapsFragment.ativarLocalizacao(permissao);
            else Toast.makeText(this, "Permissão de acesso à localização necessária!", Toast.LENGTH_SHORT).show();
        });

        btnHome = findViewById(R.id.btnHome);
        btnHome.setOnClickListener(v -> {
            mapsFragment.focarCampus();
        });

        txtBussola = findViewById(R.id.txtBussola);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        bussola = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (bussola == null && acelerometro == null) {
            bussolaAtivada = false;
        } else {
            sensorEventListener = new SensorEventListener() {
                @Override
                public void onAccuracyChanged(Sensor sensor, int accuracy) {
                }

                @Override
                public void onSensorChanged(SensorEvent event) {
                    switch (event.sensor.getType()) {
                        case Sensor.TYPE_ACCELEROMETER:
                            dadosAcelerometro = event.values.clone();
                            break;
                        case Sensor.TYPE_MAGNETIC_FIELD:
                            dadosMagnetometro = event.values.clone();
                            break;
                    }

                    // utiliza os dois vetores para construir uma matriz de rotação que representa
                    // a orientação do dispositivo em relação ao referencial terrestre
                    boolean matrizValida = SensorManager.getRotationMatrix(
                            matrizRotacao,
                            null,
                            dadosAcelerometro,
                            dadosMagnetometro
                    );

                    if (matrizValida) {
                        // extrai ângulos de orientação do dispositivo
                        SensorManager.getOrientation(matrizRotacao, orientacao);
                        float graus = (float) Math.toDegrees(orientacao[0]);
                        graus = (graus + 360) % 360;
                        String direcao = obterDirecao(graus);
                        if (bussolaAtivada) {
                            txtBussola.setText(
                                    String.format(Locale.getDefault(),
                                            "%.0f° - %s", graus, direcao)
                            );
                        }
                    }
                }
            };
        }

        btnBussola = findViewById(R.id.btnBussola);
        btnBussola.setOnClickListener(v -> {
            if (sensores) {
                if (!bussolaAtivada) {
                    bussolaAtivada = true;
                    txtBussola.setVisibility(TextView.VISIBLE);
                } else {
                    bussolaAtivada = false;
                    txtBussola.setVisibility(TextView.GONE);
                }
            } else {
                Toast.makeText(this, "Sensores não estão disponíveis!", Toast.LENGTH_SHORT).show();
            }
        });

        btnFiltro = findViewById(R.id.btnFiltro);
        btnFiltro.setOnClickListener(v -> {
            TextView txtCat = new TextView(this);
            txtCat.setText("Selecione a categoria desejada: ");

            Spinner categoria = new Spinner(this);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categorias);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            categoria.setAdapter(adapter);

            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            int padding = (int) (20 * getResources().getDisplayMetrics().density);
            layout.setPadding(padding, 0, padding, 0);
            layout.addView(txtCat);
            layout.addView(categoria);

            new AlertDialog.Builder(this)
                    .setTitle("Filtrar pontos")
                    .setView(layout)
                    .setPositiveButton("Filtrar", (d, w) -> {
                        String cat = categoria.getSelectedItem().toString();
                        mapsFragment.carregarPontos(cat);
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
        });
    }

    private String obterDirecao(float graus) {
        String[] direcoes = {
                "Norte", "Nordeste", "Leste", "Sudeste",
                "Sul", "Sudoeste", "Oeste", "Noroeste"
        };

        int indice = (int) Math.floor((graus + 22.5) / 45) % 8;

        return direcoes[indice];
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensores && sensorEventListener != null) {
            sensorManager.registerListener(
                    sensorEventListener,
                    acelerometro,
                    SensorManager.SENSOR_DELAY_UI
            );

            sensorManager.registerListener(
                    sensorEventListener,
                    bussola,
                    SensorManager.SENSOR_DELAY_UI
            );
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null && sensorEventListener != null) {
            sensorManager.unregisterListener(sensorEventListener);
        }
    }
}