package com.example.appservicesce;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.appservicesce.config.ConfigStore;
import com.example.appservicesce.config.TerminalConfig;

import java.util.ArrayList;

public class ActivityConfig extends AppCompatActivity {

    ListView simpleListView;

    public static ArrayList<Sucursal> sucursals = new ArrayList<>();

    private EditText editBaseUrl;
    private EditText editToken;
    private EditText editPosConfigId;
    private Button btnToggleToken;
    private Button btnSaveConfig;

    private boolean tokenRevealed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_config);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activity_list_item), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        this.setTitle("Configuracion");

        editBaseUrl = findViewById(R.id.editBaseUrl);
        editToken = findViewById(R.id.editToken);
        editPosConfigId = findViewById(R.id.editPosConfigId);
        btnToggleToken = findViewById(R.id.btnToggleToken);
        btnSaveConfig = findViewById(R.id.btnSaveConfig);

        bindConfigFields();
        bindSucursalList();
    }

    private void bindConfigFields() {
        App app = App.getInstance();
        ConfigStore store = app == null ? null : app.getConfigStore();
        TerminalConfig current;
        if (store == null) {
            current = TerminalConfig.empty();
        } else {
            // En debug prellenamos base URL = emulador y pos_config_id = 1 para evitar
            // tipearlos en cada reinstalacion. El token siempre lo pone el tecnico.
            current = store.readWithDebugDefaults(BuildConfig.DEBUG, "http://10.0.2.2:8000", 1);
        }

        editBaseUrl.setText(current.getBaseUrl());
        editToken.setText(current.getToken());
        editPosConfigId.setText(current.getPosConfigId() == null ? "" : String.valueOf(current.getPosConfigId()));

        btnToggleToken.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tokenRevealed = !tokenRevealed;
                editToken.setInputType(tokenRevealed
                        ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                btnToggleToken.setText(tokenRevealed ? R.string.config_token_hide : R.string.config_token_show);
                editToken.setSelection(editToken.getText().length());
            }
        });

        btnSaveConfig.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveConfig();
            }
        });
    }

    private void saveConfig() {
        String baseUrl = editBaseUrl.getText().toString().trim();
        String token = editToken.getText().toString();
        String posConfigRaw = editPosConfigId.getText().toString().trim();

        if (!isValidBaseUrl(baseUrl)) {
            editBaseUrl.setError(getString(R.string.config_invalid_url));
            editBaseUrl.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(token)) {
            editToken.setError(getString(R.string.config_invalid_token));
            editToken.requestFocus();
            return;
        }
        Integer posConfigId;
        try {
            posConfigId = Integer.parseInt(posConfigRaw);
            if (posConfigId <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            editPosConfigId.setError(getString(R.string.config_invalid_pos_config_id));
            editPosConfigId.requestFocus();
            return;
        }

        App app = App.getInstance();
        if (app == null) {
            Toast.makeText(this, R.string.error_parse_failure, Toast.LENGTH_LONG).show();
            return;
        }
        app.getConfigStore().write(new TerminalConfig(baseUrl, token, posConfigId));
        Toast.makeText(this, R.string.config_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    static boolean isValidBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isEmpty()) return false;
        String lower = baseUrl.toLowerCase();
        boolean schemeOk = lower.startsWith("http://") || lower.startsWith("https://");
        if (!schemeOk) return false;
        // Rechaza URLs con credenciales embebidas estilo "http://user:pass@host".
        String withoutScheme = baseUrl.substring(baseUrl.indexOf("://") + 3);
        if (withoutScheme.contains("@")) return false;
        if (withoutScheme.isEmpty()) return false;
        return true;
    }

    private void bindSucursalList() {
        if (sucursals.isEmpty()) {
            sucursals.add(new Sucursal(0, "Central"));
            sucursals.add(new Sucursal(1, "America"));
            sucursals.add(new Sucursal(2, "Bolivar"));
            sucursals.add(new Sucursal(3, "La Paz"));
            sucursals.add(new Sucursal(4, "Cochabamba"));
            sucursals.add(new Sucursal(5, "velasco"));
            sucursals.add(new Sucursal(6, "MegaCenter"));
            sucursals.add(new Sucursal(7, "Transitorio"));
            sucursals.add(new Sucursal(8, "Fallas"));
            sucursals.add(new Sucursal(9, "outlet"));
            sucursals.add(new Sucursal(10, "San Martin"));
            sucursals.add(new Sucursal(11, "Distribuidor"));
            sucursals.add(new Sucursal(12, "Almacen Saldos"));
            sucursals.add(new Sucursal(13, "Comercial"));
            sucursals.add(new Sucursal(14, "Ventura Mall"));
            sucursals.add(new Sucursal(15, "Ventura Arezzo"));
            sucursals.add(new Sucursal(16, "Las Brisas"));
            sucursals.add(new Sucursal(17, "Insumos"));
            sucursals.add(new Sucursal(18, "Patio Design"));
            sucursals.add(new Sucursal(19, "Patio Arezzo"));
            sucursals.add(new Sucursal(20, "Almacen Reserva"));
            sucursals.add(new Sucursal(21, "PP"));
            sucursals.add(new Sucursal(22, "Web"));
            sucursals.add(new Sucursal(23, "central_x_Mayor"));
            sucursals.add(new Sucursal(25, "Redes"));
        }

        simpleListView = (ListView) findViewById(R.id.simpleListView);
        final ArrayAdapter<Sucursal> arrayAdapter = new ArrayAdapter<Sucursal>(this,
                R.layout.item_view, R.id.itemTextView, sucursals);
        simpleListView.setAdapter(arrayAdapter);

        simpleListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int position, long l) {
                Sucursal suc = (Sucursal) arrayAdapter.getItem(position);
                Toast.makeText(getApplicationContext(), suc.name, Toast.LENGTH_SHORT).show();
                PrincipalActivity.writeFile(ActivityConfig.this, suc);

                Intent refresh = new Intent(getApplicationContext(), PrincipalActivity.class);
                startActivity(refresh);
                finish();
            }
        });
    }
}
