package com.unir.accessmapunir;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.unir.accessmapunir.database.DbHelper;
import com.unir.accessmapunir.model.Ponto;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class MapsFragment extends Fragment {
    private String[] categorias = {
            "Obstáculo",
            "Rampa",
            "Elevador"
    };
    private GoogleMap mapa;
    private FusedLocationProviderClient locationClient;
    private DbHelper dbHelper;

    private OnMapReadyCallback callback = new OnMapReadyCallback() {

        /**
         * Manipulates the map once available.
         * This callback is triggered when the map is ready to be used.
         * This is where we can add markers or lines, add listeners or move the camera.
         * In this case, we just add a marker near Sydney, Australia.
         * If Google Play services is not installed on the device, the user will be prompted to
         * install it inside the SupportMapFragment. This method will only be triggered once the
         * user has installed Google Play services and returned to the app.
         */
        @Override
        public void onMapReady(GoogleMap googleMap) {
            mapa = googleMap;
            carregarPontos("todos");

            LatLng campus = new LatLng(-8.83465431036927, -63.939428383287456);
            mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(campus, 17));

            mapa.setOnMapClickListener(new GoogleMap.OnMapClickListener() {
                @Override
                public void onMapClick(@NonNull LatLng latLng) {
                    Context context = getContext();
                    EditText titulo = new EditText(context);
                    titulo.setHint("Título do marcador");

                    TextView txtCat = new TextView(context);
                    txtCat.setText("Categoria");

                    Spinner categoria = new Spinner(context);
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, categorias);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    categoria.setAdapter(adapter);

                    EditText descricao = new EditText(context);
                    descricao.setHint("Descrição");

                    LinearLayout layout = new LinearLayout(context);
                    layout.setOrientation(LinearLayout.VERTICAL);
                    int padding = (int) (20 * getResources().getDisplayMetrics().density);
                    layout.setPadding(padding, 0, padding, 0);
                    layout.addView(titulo);
                    layout.addView(txtCat);
                    layout.addView(categoria);
                    layout.addView(descricao);

                    new AlertDialog.Builder(getContext())
                            .setTitle("Novo marcador")
                            .setView(layout)
                            .setPositiveButton("Salvar", (d, w) -> {
                                String title = titulo.getText().toString();
                                String cat = categoria.getSelectedItem().toString();
                                String desc = descricao.getText().toString();
                                String end = consultarEndereco(latLng);

                                if (title.isEmpty()) {
                                    Toast.makeText(context, "Insira um título para seu marcador!", Toast.LENGTH_SHORT).show();
                                    return;
                                } else {
                                    float cor = categoriaCor(cat);
                                    String coords = String.format("Latitude: %.6f\nLongitude: %.6f", latLng.latitude, latLng.longitude);
                                    String fulldesc = "Categoria: " + cat +
                                            "\nDescrição: " + desc + "\n" + coords + "\n" + end;
                                    Marker marker = mapa.addMarker(new MarkerOptions()
                                            .position(latLng)
                                            .title(title)
                                            .snippet(fulldesc)
                                            .icon(BitmapDescriptorFactory.defaultMarker(cor)));

                                    Ponto ponto = new Ponto(
                                            0,
                                            title,
                                            fulldesc,
                                            cat,
                                            latLng.latitude,
                                            latLng.longitude
                                    );

                                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                                    long id = dbHelper.addPonto(ponto, db);
                                    marker.setTag(id);
                                    db.close();
                                }
                            })
                            .setNegativeButton("Cancelar", null)
                            .show();
                }
            });

            mapa.setOnMarkerClickListener(marker -> {
                Context context = getContext();
                TextView titulo = new TextView(context);
                TextView descricao = new TextView(context);

                titulo.setText(marker.getTitle());
                titulo.setTextSize(25f);
                descricao.setText(marker.getSnippet());
                descricao.setTextSize(15f);

                LinearLayout layout = new LinearLayout(context);
                layout.setOrientation(LinearLayout.VERTICAL);
                int padding = (int) (20 * getResources().getDisplayMetrics().density);
                layout.setPadding(padding, 0, padding, 0);
                layout.addView(titulo);
                layout.addView(descricao);

                new AlertDialog.Builder(getContext())
                        .setTitle("Detalhes")
                        .setView(layout)
                        .setPositiveButton("Fechar", null)
                        .setNegativeButton("Excluir", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                SQLiteDatabase db = dbHelper.getWritableDatabase();
                                Object tag = marker.getTag();

                                if (tag == null) {
                                    Toast.makeText(context, "Não foi possível identificar o ponto", Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                long id = ((Number) tag).longValue();
                                dbHelper.deletePonto(id, db);
                                db.close();

                                marker.remove();
                            }
                        })
                        .show();

                return true;
            });
        }
    };

    @Override
    public void onCreate(@org.jspecify.annotations.Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        locationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_maps, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SupportMapFragment mapFragment =
                (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(callback);
        }
        dbHelper = new DbHelper(requireContext());
    }

    private float categoriaCor(String categoria) {
        switch (categoria) {
            case "Rampa":
                return BitmapDescriptorFactory.HUE_CYAN;
            case "Elevador":
                return BitmapDescriptorFactory.HUE_BLUE;
            default:
                return BitmapDescriptorFactory.HUE_RED;
        }
    }

    private String consultarEndereco(LatLng latLng) {
        Geocoder geocoder = new Geocoder(
                requireContext(),
                Locale.getDefault()
        );

        try {
            List<Address> enderecos = geocoder.getFromLocation(
                    latLng.latitude,
                    latLng.longitude,
                    1
            );

            if (enderecos != null && !enderecos.isEmpty()) {
                Address endereco = enderecos.get(0);
                return "\n" + endereco.getAddressLine(0);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return "";
    }

    public void ativarLocalizacao(boolean flag) {
        if (mapa == null || !flag) return;

        try {
            mapa.setMyLocationEnabled(true);

            locationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            LatLng posicao = new LatLng(
                                    location.getLatitude(),
                                    location.getLongitude()
                            );

                            mapa.animateCamera(
                                    CameraUpdateFactory.newLatLngZoom(posicao, 18)
                            );
                        } else {
                            Toast.makeText(
                                    requireContext(),
                                    "Não foi possível obter a localização.",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    });
        } catch (SecurityException e) {
            e.printStackTrace();
        }
    }

    public void focarCampus() {
        LatLng campus = new LatLng(-8.83465431036927, -63.939428383287456);
        mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(campus, 17));
    }

    public void carregarPontos(String categoria) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Ponto> pontos = dbHelper.porCategoria(categoria, db);
        db.close();

        mapa.clear();
        for (Ponto ponto : pontos) {
            LatLng posicao = new LatLng(
                    ponto.getLat(),
                    ponto.getLng()
            );

            Marker marker = mapa.addMarker(new MarkerOptions()
                    .position(posicao)
                    .title(ponto.getTitulo())
                    .snippet(ponto.getCat() + "\n" + ponto.getDesc())
                    .icon(BitmapDescriptorFactory.defaultMarker(
                            categoriaCor(ponto.getCat())
                    )));
            marker.setTag(ponto.getId());
        }
    }
}