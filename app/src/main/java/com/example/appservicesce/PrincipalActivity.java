package com.example.appservicesce;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Camera;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Message;
import android.text.Editable;
import android.text.Html;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView.OnEditorActionListener;
import android.util.Base64;
import android.util.Log;
import android.util.SparseArray;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager.widget.ViewPager;

import com.android.volley.Cache;
import com.android.volley.Network;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.BasicNetwork;
import com.android.volley.toolbox.DiskBasedCache;
import com.android.volley.toolbox.HurlStack;
import com.android.volley.toolbox.StringRequest;
import com.example.appservicesce.config.ConfigStore;
import com.example.appservicesce.config.TerminalConfig;
import com.example.appservicesce.data.ArticuloRepository;
import com.example.appservicesce.data.QueryParams;
import com.example.appservicesce.data.QueryState;
import com.example.appservicesce.model.Articulo;
import com.example.appservicesce.model.Disponibilidad;
import com.google.android.gms.vision.CameraSource;
import com.google.android.gms.vision.Detector;
import com.google.android.gms.vision.barcode.Barcode;
import com.google.android.gms.vision.barcode.BarcodeDetector;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.shape.ShapeAppearanceModel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class PrincipalActivity extends AppCompatActivity {

    private SurfaceView surfaceView;
    private BarcodeDetector barcodeDetector;
    private CameraSource cameraSource;
    private static final int REQUEST_CAMERA_PERMISSION = 201;
    private ToneGenerator toneGen1;
    private TextView barcodeText;
    private String barcodeData;

    // Backend URL ya no vive hardcodeada aqui; se arma en ApiOdooClient a partir de
    // TerminalConfig persistido en ConfigStore (feature 001).

    private int i = 0;
    NavigationView btnRequest;
    // Estado para re-consulta por sucursal (feature 001): sobreescribe pos_config_id
    // default de la terminal cuando el operador toca un boton de sucursal distinta.
    private Integer posConfigIdOverride = null;
    // Ultimo resultado para re-consulta por talla/color.
    private Articulo lastArticulo = null;
    private static final String TAG = "PrincipalActivity";

    public boolean sw = true;
    public Integer sucursalEnable = -1;


    final String[] color = { "Amarillo", "Azul", "Beige", "Marron", "Estampado", "Gris", "Metalico", "Multicolor", "Naranja", "Negro", "Rojo", "Rosa", "Verde", "Violeta", "Plateado", "Dorado", "Blanco", "Animale Print", "Transparente", "Bronze" };
    final String[] hexadecimal = { "#FFD300", "#1630BE", "#D7D7A8", "#804000", "#ESTAMPADO", "#9B9B9B","#535654", "#MULTICOLOR", "#FFA500", "#000000", "#FF0000", "#FFC0CB", "#00913F", "#4C2882", "#E3E4E5", "#CFB53B", "#FFFFFF",  "#ANIMAL", "#FFFFFF", "#BF8970"  };
    final String[] sucursales = { "Central" , "America", "Bolivar", "La Paz", "Cochabamba", "velasco", "MegaCenter", "Transitorio", "Fallas", "outlet", "San Martin", "Distribuidor", "Almacen Saldos", "Comercial", "Ventura Mall", "Ventura Arezzo", "Las Brisas", "Insumos", "Patio Design", "Patio Arezzo", "Almacen Reserva", "PP", "Web", "central_x_Mayor", "", "Redes"  };

    public Integer textNormal = 10;

    public Integer textInter = 15;
    public Integer textBigger = 20;

    public Integer idAlmacen = -1;
    public Integer idTalla = -1;
    public Integer idColor = -1;
    public static Integer confAlmacen = -1;

    public static Integer bitSuc = 8311799;
    public static Integer bitTam = 8497109;
    public static Integer bitCol = 67111108;

    EditText textCodeBar;
    ImageView imageView;
    Button buttonCamera;
    Boolean switchCamera = true;
    LinearLayout textViewDetails;

    ListView simpleListView;
    TextView textViewSucursal;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        //setContentView(R.layout.activity_principal);
        //if(getResources().getDisplayMetrics().widthPixels>getResources().getDisplayMetrics().heightPixels)
        if(isLandscape(this))
        {
            //Toast.makeText(this,"Screen switched to Landscape mode",Toast.LENGTH_SHORT).show();
            setContentView(R.layout.activity_principal);
        }
        else
        {
            //Toast.makeText(this,"Screen switched to Portrait mode",Toast.LENGTH_SHORT).show();
            setContentView(R.layout.activity_principal_portrait);

            toneGen1 = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
            surfaceView = findViewById(R.id.surface_view);
            surfaceView.setVisibility(View.GONE);
            //initialiseDetectorsAndSources();
            textViewDetails = findViewById(R.id.textViewDetails);

            buttonCamera = (Button)findViewById(R.id.buttonCamera);
            buttonCamera.setOnClickListener(new View.OnClickListener(){
                @Override
                public void onClick(View view) {
                    // click handling code
                    if(switchCamera){
                        switchCamera = false;
                        imageView.setVisibility(View.GONE);
                        textViewDetails.setVisibility(View.GONE);
                        surfaceView.setVisibility(View.VISIBLE);
                        initialiseDetectorsAndSources();
                    }else{
                        switchCamera = true;
                        cameraSource.stop();
                        //cameraSource.release();
                        surfaceView.setVisibility(View.GONE);
                        imageView.setVisibility(View.VISIBLE);
                        textViewDetails.setVisibility(View.VISIBLE);
                    }

                }
            });

        }

        // Header: muestra el pos_config_id configurado para esta terminal. Reemplaza
        // el label legacy "Sucursal: XXX" que leia una tabla hardcodeada de 25 ids.
        textViewSucursal = (TextView) findViewById(R.id.textViewSucursal);
        refreshTerminalHeader();


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        if(isTablet(this)){
            textNormal=10;
            textInter=15;
            textBigger=20;
        }else{
            textNormal=8;
            textInter=12;
            textBigger=10;
        }

        imageView = (ImageView) findViewById(R.id.imageViewPicture);
        textCodeBar = (EditText)findViewById(R.id.editTextCode);

        // El campo queda vacio al iniciar. El operador escanea o tipea y presiona
        // Enter para buscar. Ya no se prellena en debug: generaba confusion al
        // abrir la app con un codigo que podia o no corresponder a un articulo real.

        textCodeBar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                Log.i("aqui", s.toString());
                // Disparo automatico SOLO cuando el evento inserta varios caracteres de
                // golpe (count > 1): lector de barras pegando el codigo entero, o un
                // paste del portapapeles. El tipeo manual (count == 1 por tecla) no
                // dispara; el operador cierra con Enter / IME action para buscar.
                // Minimo 5 caracteres totales en cualquier caso.
                if (count > 1 && s.length() > 4) {
                    triggerQuery(textCodeBar.getText().toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });

        // Dispatch manual: apretar Enter (o Done/Search/Go del teclado) dispara la
        // consulta con lo que haya en el campo, sin importar el largo. Util para
        // tipear codigos de prueba cuando no hay lector de barras real.
        textCodeBar.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        textCodeBar.setOnEditorActionListener(new android.widget.TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(android.widget.TextView v, int actionId, KeyEvent event) {
                boolean fired =
                        actionId == EditorInfo.IME_ACTION_SEARCH
                        || actionId == EditorInfo.IME_ACTION_DONE
                        || actionId == EditorInfo.IME_ACTION_GO
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                                && event.getAction() == KeyEvent.ACTION_DOWN);
                if (fired) {
                    String code = textCodeBar.getText().toString().trim();
                    if (!code.isEmpty()) {
                        triggerQuery(code);
                    }
                    return true;
                }
                return false;
            }
        });

        TextView txt= (TextView) findViewById(R.id.textViewSucursal); //txt is object of TextView
        //txt.setMovementMethod(LinkMovementMethod.getInstance());
        txt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                // Abre la pantalla de configuracion SIN cerrar PrincipalActivity.
                // El finish() previo dejaba la pila vacia: al guardar en Config
                // y hacer finish() alli, no habia activity al que volver y la app
                // se cerraba. Ahora al guardar vuelve a esta Activity.
                Intent openSucursal = new Intent(getApplicationContext(), ActivityConfig.class);
                startActivity(openSucursal);
            }
        });

        //if(isLandscape(this))
            //textCodeBar.setText("294841i24r611");


        /*listViewConfig=(ListView)findViewById(R.id.listViewConfig);

        textViewConfig=(TextView)findViewById(R.id.itemTextView);
        listItemConfig = getResources().getStringArray(R.array.array_sucursal);
        final ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                R.layout.item_view, R.id.itemTextView,  listItemConfig);
        listViewConfig.setAdapter(adapter);*/

        // array objects
        /*String courseList[] = {"C-Programming", "Data Structure", "Database", "Python",
                "Java", "Operating System", "Compiler Design", "Android Development"};

        simpleListView = (ListView) findViewById(R.id.simpleListView);

        ArrayAdapter<String> arrayAdapter = new ArrayAdapter<String>(this,
                R.layout.item_view, 0, courseList);
        //simpleListView.setAdapter(arrayAdapter);

        simpleListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int position, long l) {
                // TODO Auto-generated method stub
                String value=arrayAdapter.getItem(position);
                Toast.makeText(getApplicationContext(),value,Toast.LENGTH_SHORT).show();

            }
        });*/

        // El prefill de debug se hace mas arriba, antes del TextWatcher, para
        // que al abrir la app no se dispare una consulta sin que el operador
        // haya escaneado nada.

    }

    public void updateSucursal(String name){
        textViewSucursal = (TextView) findViewById(R.id.textViewSucursal);
        textViewSucursal.setText(textViewSucursal.getText()+" "+name.toUpperCase());
    }

    // Nombre de la sucursal cacheado desde la ultima respuesta exitosa; se usa en
    // el header para mostrar "Sucursal: NOMBRE" en vez del pos_config_id crudo.
    private String lastSucursalName = null;

    // Codigo de barras del ultimo scan exitoso. Se usa cuando el operador toca un
    // boton de sucursal/talla/color para re-consultar, dado que textCodeBar puede
    // estar vacio en ese momento (disabledQuerty lo limpio tras el ultimo render).
    private String lastCodeBar = null;

    // Dedup simple: no disparamos dos consultas identicas en menos de 500 ms.
    private String lastFiredSignature = null;
    private long lastFiredAt = 0L;

    // URL de la ultima imagen que cargamos con exito. Si el proximo resultado
    // trae el mismo image_src (p. ej. cambio de sucursal o talla del mismo
    // articulo), evitamos lanzar otro ImageLoadTask: la imagen ya esta pintada
    // y recargarla solo genera un "parpadeo" visual en blanco sin aportar nada.
    private String lastImageUrl = null;

    private void refreshTerminalHeader() {
        if (textViewSucursal == null) return;
        App app = App.getInstance();
        Integer posConfigId = null;
        if (app != null) {
            posConfigId = app.getConfigStore().read().getPosConfigId();
        }
        if (posConfigId == null) {
            textViewSucursal.setText("Sucursal: (tocá aquí para configurar)");
            return;
        }
        if (lastSucursalName != null && !lastSucursalName.isEmpty()) {
            textViewSucursal.setText("Sucursal: " + lastSucursalName.toUpperCase());
        } else {
            // Todavia no tenemos el nombre (ningun escaneo exitoso). Mostramos solo
            // "Sucursal: ..." para no sorprender al operador con un numero crudo.
            textViewSucursal.setText("Sucursal: ...");
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        refreshTerminalHeader();
        // Al abrir la app o volver de otra Activity NO disparamos la consulta
        // automaticamente: el operador busca cuando escanea un codigo o presiona
        // Enter. Solo limpiamos el area de error si la config esta incompleta,
        // para que un mensaje viejo no quede visible tras arreglar la config.
        App app = App.getInstance();
        if (app == null) return;
        if (!app.getConfigStore().read().isComplete()) {
            clearResultArea();
        }
    }

    private void clearResultArea() {
        LinearLayout linearLayout = (LinearLayout) findViewById(R.id.linear_Layout_Details);
        if (linearLayout == null) return;
        TextView textView1 = (TextView) linearLayout.findViewById(R.id.textViewDetails1);
        if (textView1 != null) {
            textView1.setText("");
            textView1.setOnClickListener(null);
        }
        TextView textView2 = (TextView) linearLayout.findViewById(R.id.textViewDetails2);
        if (textView2 != null) textView2.setText("");
    }

    public void reloadColor(Shoes shoes, EditText textCode){
        this.idAlmacen = shoes.getIdAlmacen();
        this.idTalla = shoes.getIdTalla();
        this.idColor = shoes.getIdColor();

        LinearLayout ls = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal);
        Button buttonAlm = (Button)ls.findViewById(bitSuc + shoes.getIdAlmacen()); //ls.findViewWithTag("Sucursal_"+shoes.getIdAlmacen());
        buttonAlm.setBackground(button_Active());
        LinearLayout lt = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Talla);
        Button buttonTalla = (Button)lt.findViewById(bitTam + shoes.getIdTalla()); //lt.findViewWithTag("Talla_"+shoes.getIdTalla());
        buttonTalla.setBackground(button_Active());
        textCode.setText(shoes.getLotCodigoBarras());

        //String data = readFile(this);
        this.idAlmacen = this.confAlmacen; //Integer.parseInt(data.trim());
        this.idTalla = -1;
        this.idColor = -1;
    }

    public GradientDrawable button_Normal(){
        GradientDrawable gd1 = new GradientDrawable();
        gd1.setColor(0xFFCCCCCC); // Changes this drawbale to use a single color instead of a gradient
        gd1.setCornerRadius(10);
        gd1.setStroke(1, 0xFF888888);
        return gd1;
    }

    public GradientDrawable button_Active(){
        GradientDrawable gd1 = new GradientDrawable();
        gd1.setColor(0xFF888888); // Changes this drawbale to use a single color instead of a gradient
        gd1.setCornerRadius(10);
        gd1.setStroke(1, 0xFF888888);
        return gd1;
    }

    public GradientDrawable button_DisActive(){
        GradientDrawable gd1 = new GradientDrawable();
        gd1.setColor(0xFFEEEEEE); // Changes this drawbale to use a single color instead of a gradient
        gd1.setCornerRadius(10);
        gd1.setStroke(0, 0xFFFFFFFF);
        return gd1;
    }

    public GradientDrawable button_Color(String color){
        GradientDrawable gd1 = new GradientDrawable();
        if(color.equals("#ANIMAL") || color.equals("#ESTAMPADO") || color.equals("#MULTTICOLOR"))
            gd1.setColor(ColorStateList.valueOf(Color.TRANSPARENT));
        else
            gd1.setColor(Color.parseColor(color)); // Changes this drawbale to use a single color instead of a gradient
        gd1.setCornerRadius(10);
        gd1.setStroke(1, 0xFF888888);
        return gd1;
    }

    public void disabledQuerty(EditText textCode){
        textCode.setText("");
        textCode.setEnabled(true);
        textCode.setFocusable(true);
        textCode.setFocusableInTouchMode(true);

        textCode.requestFocus();
        if(textCode.requestFocus()) {
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
    }

    public void createButtons(List<Shoes> listShoes, EditText textCode){

        //Log.i("ListSize", "" + listShoes.size());
        //LinearLayout ls = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal);
        LinearLayout ls1 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal_1);
        LinearLayout ls2 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal_2);
        LinearLayout ls3 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal_3);
        LinearLayout lt1 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Talla_1);
        LinearLayout lt2 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Talla_2);
        LinearLayout lt3 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Talla_3);
        LinearLayout lc = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Color);
        LinearLayout lc1 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Color_1);
        LinearLayout lc2 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Color_2);
        LinearLayout lc3 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Color_3);

        Typeface typeface = ResourcesCompat.getFont(this.getBaseContext(), R.font.made_tommy_light);

        ArrayList<Integer> listS = new ArrayList<Integer>();
        ArrayList<Integer> listT = new ArrayList<Integer>();
        ArrayList<Integer> listC = new ArrayList<Integer>();
        for (int i = 0; i < listShoes.size(); i++) {
            //Button button = (Button)findViewById (i);
            Shoes shoes = listShoes.get(i);

            if(!listS.contains(shoes.getIdAlmacen())) {
                listS.add(shoes.getIdAlmacen());
                Log.i("ButtonSucursal", "" + shoes.getIdAlmacen());

                //Button buttonS = new MaterialButton(this, null, R.attr.myButtonStyle);
                Button buttonS = new Button(this);
                buttonS.setId(bitSuc + shoes.getIdAlmacen());
                buttonS.setTag(shoes);
                buttonS.setText(shoes.getAlmacen());
                //buttonS.setWidth(80);
                //buttonS.setHeight(20);
                buttonS.setTextSize(textNormal);
                buttonS.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
                buttonS.setPadding(10,10,10,10);

                buttonS.setBackground(button_Normal());

                buttonS.setTypeface(typeface);

                //buttonS.setBackgroundDrawable(R.drawable.button_border);

                //buttonS.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#CCCCCC")));

                //buttonS.setX(20);
                //buttonS.setY(20);
                //buttonS.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.FILL_PARENT,     LinearLayout.LayoutParams.WRAP_CONTENT));
                //LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.1f);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.2f);
                //params.width = 100;
                params.height = 50;
                //params.leftMargin = (listS.size()-1) * 115;

                params.setMargins(10,0,10,0);
                buttonS.setLayoutParams(params);
                buttonS.setGravity(Gravity.CENTER);

                if(listS.size()<=5)
                    ls1.addView(buttonS, params);
                    //Log.i("Sucursal_1", "" + buttonS);
                else if(listS.size()>5 && listS.size()<=10)
                    ls2.addView(buttonS, params);
                else
                    ls3.addView(buttonS, params);
                    //Log.i("Sucursal_2", "" + buttonS);

                buttonS.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        //Toast.makeText(MainActivityTabs.this,v.toString() ,Toast.LENGTH_SHORT).show();
                        //Log.i("Sucursal", "" + v.getId() +"-"+ v.getTag());
                        //sucursalEnable = v.getTag().toString();
                        Shoes shoes = (Shoes)v.getTag();
                        idAlmacen = shoes.getIdAlmacen();
                                //v.setBackgroundDrawable(getResources().getDrawable(R.drawable.whatever));
                        enabledButtons(listShoes,idAlmacen,-1,-1);

                        // FR-021: re-consulta contra esa sucursal usando su pos_config_id.
                        // Si no vino (regresion del backend), queda visual, no re-consulta.
                        Integer posConfigIdForButton = shoes.getPosConfigId();
                        if (posConfigIdForButton != null && posConfigIdForButton > 0) {
                            posConfigIdOverride = posConfigIdForButton;
                            idTalla = -1;
                            idColor = -1;
                            triggerQuery(textCodeBar.getText().toString());
                        } else {
                            Log.w("SUCURSAL", "Boton sin pos_config_id: no se re-consulta");
                        }
                    }
                });
            }

            if(!listT.contains(shoes.getIdTalla())) {
                listT.add(shoes.getIdTalla());
                Log.i("ButtonTalla", "" + shoes.getIdTalla());

                Button buttonT = new Button(this);
                buttonT.setId(bitTam + shoes.getIdTalla());
                buttonT.setTag(shoes);
                buttonT.setText(shoes.getTalla());
                //buttonT.setWidth(30);
                //buttonT.setHeight(20);
                buttonT.setTextSize(textInter);
                buttonT.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
                buttonT.setPadding(10,10,10,10);

                buttonT.setBackground(button_Normal());

                buttonT.setTypeface(typeface);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.2f);
                params.height = 50;
                params.setMargins(10,0,10,0);
                buttonT.setLayoutParams(params);
                buttonT.setGravity(Gravity.CENTER);
                buttonT.setIncludeFontPadding(false);
                //lt.addView(buttonT, params);
                if(listT.size()<=5)
                    lt1.addView(buttonT, params);
                else if(listT.size()>5 && listT.size()<=10)
                    lt2.addView(buttonT, params);
                else
                    lt3.addView(buttonT, params);

                buttonT.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        //Toast.makeText(MainActivityTabs.this,v.toString() ,Toast.LENGTH_SHORT).show();
                        //Log.i("Talla", "" + v.getId() +"-"+ v.getTag());
                        Shoes shoes = (Shoes)v.getTag();
                        idTalla = shoes.getIdTalla();
                        enabledButtons(listShoes,idAlmacen,idTalla,-1);
                    }
                });
            }

            if(!listC.contains(shoes.getIdColor())) {
                listC.add(shoes.getIdColor());
                Log.i("ButtonColor", "" + shoes.getIdColor());

                Button buttonC = new Button(this);
                buttonC.setId(bitCol + shoes.getIdColor());
                buttonC.setTag(shoes);
                buttonC.setText(shoes.getColor());
                buttonC.setHint(shoes.getLotCodigoBarras());

                //buttonC.setWidth(50);
                //buttonC.setHeight(50);
                buttonC.setTextSize(textNormal);
                buttonC.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
                buttonC.setPadding(10,10,10,10);

                //Log.i("Color",shoes.getColor());
                // El backend devuelve el color "fantasia" (p. ej. "Azul Rey",
                // "Rosa Pastel", "Verde Oliva") y nuestra paleta tiene 20 colores
                // base. Normalizamos sin acentos / mayusculas y buscamos un color
                // base como palabra dentro del nombre fantasia; si matchea usamos
                // ese hex, si no cae a gris neutro. Esto reemplaza al indexOf exacto
                // que devolvia -1 para casi todo y pintaba todo gris.
                int index = findColorIndex(color, shoes.getColor());
                if (index < 0) {
                    Log.w("ColorMatch", "sin match para '" + shoes.getColor() + "' (se pinta gris)");
                }
                String hexa = index >= 0 ? hexadecimal[index] : "#CCCCCC";
                //Log.i("Hexa",hexa);
                String textColor = "#FFFFFF";
                if(hexa.equals("#FFFFFF"))
                    textColor = "#000000";
                buttonC.setTextColor(ColorStateList.valueOf(Color.parseColor(textColor)));

                if(hexa.equals("#ANIMAL"))
                    buttonC.setBackgroundResource(R.mipmap.ic_testing_logo);
                else if(hexa.equals("#ESTAMPADO"))
                    buttonC.setBackgroundResource(R.mipmap.ic_estampado);
                else if(hexa.equals("#MULTICOLOR"))
                    buttonC.setBackgroundResource(R.mipmap.ic_multicolor);
                else
                    buttonC.setBackground(button_Color(hexa));

                buttonC.setTypeface(typeface);
                //buttonC.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(hexa)));

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.2f);
                params.height = 50;
                params.setMargins(10,0,10,0);
                buttonC.setLayoutParams(params);
                //buttonC.setGravity(Gravity.CENTER_VERTICAL|Gravity.CENTER_HORIZONTAL);

                //lc.addView(buttonC, params);
                if(listC.size()<=5)
                    lc1.addView(buttonC, params);
                else if(listC.size()>5 && listC.size()<=10)
                    lc2.addView(buttonC, params);
                else
                    lc3.addView(buttonC, params);

                //ShapeableImageView buttonC = new ShapeableImageView(this);
                /*ImageView buttonC = new ImageView(this);
                buttonC.setTag("Color_"+shoes.getIdColor());
                //buttonC.setImageResource(R.mipmap.ic_testing_logo_round);
                buttonC.setClipToOutline(true);

                int index = Arrays.asList(color).indexOf(shoes.getColor());
                String hexa = hexadecimal[index];
                String textColor = "#FFFFFF";
                if(hexa.equals("#FFFFFF"))
                    textColor = "#000000";
                //buttonC.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(hexa)));
                buttonC.setBackgroundColor(Color.parseColor(hexa));
                buttonC.setPadding(5,5,5,5);
                buttonC.setScaleType(ImageView.ScaleType.CENTER_CROP);*/

                /*Bitmap bitmap1 = BitmapFactory.decodeResource(this.getResources(),R.drawable.ic_testing_logo_background);
                Bitmap circularBitmap1 = ImageConverter.getRoundedCornerBitmap(bitmap1, 100);
                Bitmap bitmap2 = BitmapFactory.decodeResource(this.getResources(),R.drawable.side_nav_bar);
                Bitmap circularBitmap2 = ImageConverter.getRoundedCornerBitmap(bitmap2, 100);
                //buttonC.setImageBitmap(circularBitmap1);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(100, 100);
                //params.width=50;
                //params.height=50;
                buttonC.setLayoutParams(params);

                //buttonC.setGravity(Gravity.CENTER_VERTICAL|Gravity.CENTER_HORIZONTAL);
                lc.addView(buttonC, params);*/

                buttonC.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Shoes shoes = (Shoes)v.getTag();
                        idColor = shoes.getIdColor();
                        Log.i("TAG", "" + shoes);
                        Button button = (Button) lc.findViewById(bitCol + shoes.getIdColor()); //lc.findViewWithTag(shoes);
                        Log.i("BUTTON", "" + button);
                        String codebar = button.getHint().toString();
                        //Toast.makeText(PrincipalActivity.this, codebar , Toast.LENGTH_SHORT).show();

                        Shoes newShoes = null;
                        Shoes shoe = new Shoes(idAlmacen, "", idTalla, "", idColor, "", "");
                        if(idAlmacen > -1 && idTalla > -1 && idColor > -1)
                            newShoes = shoes.findShoes(listShoes, shoe);
                        if(newShoes == null)
                            newShoes = shoes;

                        reloadColor(newShoes, textCode);
                        //textCode.setText(codebar);
                        Log.i("Color", "" + v.getId() +"-"+ v.getTag());
                        //enabledButtons(listShoes,"","",color.replace("Color_",""));
                    }
                });
            }
            //Log.i("List Size", "" + listC.size());
            //Log.i(TAG,"Buttons :" + i);
        }
        //createButtonsTallas(listShoes);
    }

    public void deleteButtons(){
        //Log.i("ListSize", "" + listShoes.size());
        LinearLayout ls1 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal_1);
        LinearLayout ls2 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal_2);
        LinearLayout ls3 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal_3);
        LinearLayout lt1 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Talla_1);
        LinearLayout lt2 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Talla_2);
        LinearLayout lt3 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Talla_3);
        LinearLayout lc1 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Color_1);
        LinearLayout lc2 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Color_2);
        LinearLayout lc3 = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Color_3);

        ls1.removeAllViews();
        ls2.removeAllViews();
        ls3.removeAllViews();
        lt1.removeAllViews();
        lt2.removeAllViews();
        lt3.removeAllViews();
        lc1.removeAllViews();
        lc2.removeAllViews();
        lc3.removeAllViews();

        /*ArrayList<Integer> listS = new ArrayList<Integer>();
        ArrayList<Integer> listT = new ArrayList<Integer>();
        ArrayList<Integer> listC = new ArrayList<Integer>();
        for (int i = 0; i < listShoes.size(); i++) {

        }*/
    }


    public void enabledButtons(List<Shoes> listShoes, Integer idSucursal, Integer idTalla, Integer idColor){
        Log.i("Sucursal", "" + idSucursal);
        Log.i("Talla", "" + idTalla);
        LinearLayout ls = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Sucursal);
        LinearLayout lt = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Talla);
        LinearLayout lc = (LinearLayout) findViewById(R.id.linear_Layout_Buttons_Color);

        ArrayList<Integer> listS = new ArrayList<Integer>();
        for (int i = 0; i < listShoes.size(); i++) {
            Shoes shoes = listShoes.get(i);
            //String tagAlmacen = "Sucursal_" + shoes.getIdAlmacen();
            if (!listS.contains(shoes.getIdAlmacen())) {
                listS.add(shoes.getIdAlmacen());
                Button button = (Button) ls.findViewById(bitSuc + shoes.getIdAlmacen()); //ls.findViewWithTag(tagAlmacen);
                Log.i("sucursal disabled", "" + button.getTag());
                //button.setBackgroundDrawable(getResources().getDrawable(R.color.grey));
                //button.setBackgroundColor(Color.LTGRAY);
                //button.setPressed(false);

                button.setBackground(button_Normal());
                //button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#CCCCCC")));
            }
        }

        if(idSucursal > -1){
            Button b = (Button) ls.findViewById(bitSuc + idSucursal); //ls.findViewWithTag(TagSucursal);
            //b.setBackgroundColor(Color.rgb(81,209,246));

            b.setBackground(button_Active());
            //b.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#888888")));

            ArrayList<Integer> listT = new ArrayList<Integer>();
            for (int i = 0; i < listShoes.size(); i++) {
                Shoes shoes = listShoes.get(i);
                //String tagTalla = "Talla_" + shoes.getIdTalla();
                if (!listT.contains(shoes.getIdTalla())) {
                    listT.add(shoes.getIdTalla());
                    Button button = (Button) lt.findViewById(bitTam + shoes.getIdTalla()); //lt.findViewWithTag(tagTalla);
                    Log.i("talla disabled", "" + button.getTag());

                    button.setBackground(button_DisActive());
                    //button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#CCCCCC")));
                    button.setEnabled(false);
                }
            }
            listT = new ArrayList<Integer>();
            for (int i = 0; i < listShoes.size(); i++) {
                Shoes shoes = listShoes.get(i);
                //String tagTalla = "Talla_" + shoes.getIdTalla();
                if ((shoes.getIdAlmacen() == idSucursal) && !listT.contains(shoes.getIdTalla())) {
                    listT.add(shoes.getIdTalla());
                    Button button = (Button) lt.findViewById(bitTam + shoes.getIdTalla()); //lt.findViewWithTag(tagTalla);
                    Log.i("talla enabled", "" + button.getTag());
                    button.setBackground(button_Normal());
                    button.setEnabled(true);
                }
            }

            ArrayList<Integer> listC = new ArrayList<Integer>();
            for (int i = 0; i < listShoes.size(); i++) {
                Shoes shoes = listShoes.get(i);
                //String tagColor = "Color_" + shoes.getIdColor();
                if (!listC.contains(shoes.getIdColor())) {
                    listC.add(shoes.getIdColor());
                    Button button = (Button) lc.findViewById(bitCol + shoes.getIdColor());
                    Log.i("color disabled", "" + button.getTag());
                    //button.setEnabled(false);
                    //button.setTextColor(button.getBackgroundTintList());
                    button.setVisibility(View.INVISIBLE);
                }
            }
            listC = new ArrayList<Integer>();
            for (int i = 0; i < listShoes.size(); i++) {
                Shoes shoes = listShoes.get(i);
                //String tagColor = "Color_" + shoes.getIdColor();
                if ((shoes.getIdAlmacen() == idSucursal) && !listC.contains(shoes.getIdColor())) {
                    listC.add(shoes.getIdColor());
                    Button button = (Button) lc.findViewById(bitCol + shoes.getIdColor());
                    button.setHint(shoes.getLotCodigoBarras());
                    Log.i("color enabled", "" + button.getTag());
                    //button.setEnabled(true);
                    button.setVisibility(View.VISIBLE);
                }
            }
        }



        if(idTalla > -1){

            /*ArrayList<Integer> listT = new ArrayList<Integer>();
            for (int i = 0; i < listShoes.size(); i++) {
                Shoes shoes = listShoes.get(i);
                //String tagTalla = "Talla_" + shoes.getIdTalla();
                if (!listT.contains(shoes.getIdTalla())) {
                    listT.add(shoes.getIdTalla());
                    Button button = (Button) lt.findViewById(bitTam + shoes.getIdTalla()); //lt.findViewWithTag(tagTalla);
                    Log.i("talla disabled", "" + button.getTag());
                    //button.setBackgroundDrawable(getResources().getDrawable(R.color.grey));
                    button.setBackground(button_Normal());
                    //button.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#CCCCCC")));
                    //button.setEnabled(false);
                }
            }*/

            Button b = (Button) lt.findViewById(bitTam + idTalla); //lt.findViewWithTag(TagTalla);
            b.setBackground(button_Active());
            b.setEnabled(true);
            //b.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#888888")));

            ArrayList<Integer> listC = new ArrayList<Integer>();
            for (int i = 0; i < listShoes.size(); i++) {
                Shoes shoes = listShoes.get(i);
                //String tagColor = "Color_" + shoes.getIdColor();
                if (!listC.contains(shoes.getIdColor())) {
                    listC.add(shoes.getIdColor());
                    Button button = (Button) lc.findViewById(bitCol + shoes.getIdColor());
                    Log.i("color disabled", "" + button.getTag());
                    //button.setEnabled(false);
                    //button.setTextColor(button.getBackgroundTintList());
                    button.setVisibility(View.INVISIBLE);
                }
            }
            listC = new ArrayList<Integer>();
            for (int i = 0; i < listShoes.size(); i++) {
                Shoes shoes = listShoes.get(i);
                //String tagColor = "Color_" + shoes.getIdColor();
                if ((shoes.getIdAlmacen() == idSucursal) && (shoes.getIdTalla() == idTalla)  && !listC.contains(shoes.getIdColor())) {
                    listC.add(shoes.getIdColor());
                    Button button = (Button) lc.findViewById(bitCol + shoes.getIdColor());
                    button.setHint(shoes.getLotCodigoBarras());
                    Log.i("color enabled", "" + button.getTag());
                    //button.setEnabled(true);
                    button.setVisibility(View.VISIBLE);
                }
            }
        }
    }

    public static boolean isTablet(Context ctx){
        return (ctx.getResources().getConfiguration().screenLayout & Configuration.SCREENLAYOUT_SIZE_MASK) >= Configuration.SCREENLAYOUT_SIZE_LARGE;
    }

    public static boolean isLandscape(Context ctx){
        return (ctx.getResources().getDisplayMetrics().widthPixels > ctx.getResources().getDisplayMetrics().heightPixels);
    }

    private void initialiseDetectorsAndSources() {

        //Toast.makeText(getApplicationContext(), "Barcode scanner started", Toast.LENGTH_SHORT).show();


        barcodeDetector = new BarcodeDetector.Builder(this)
                .setBarcodeFormats(Barcode.ALL_FORMATS)
                .build();

        cameraSource = new CameraSource.Builder(this, barcodeDetector)
                .setRequestedPreviewSize(1920, 1080)
                .setAutoFocusEnabled(true) //you should add this feature
                .build();

        surfaceView.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                try {
                    if (ActivityCompat.checkSelfPermission(PrincipalActivity.this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        cameraSource.start(surfaceView.getHolder());

                        /*Camera mCam = Camera.open();
                        Camera.Parameters p = mCam.getParameters();
                        p.setFlashMode(Camera.Parameters.FLASH_MODE_TORCH);
                        mCam.setParameters(p);
                        SurfaceTexture mPreviewTexture = new SurfaceTexture(0);
                        try {
                            mCam.setPreviewTexture(mPreviewTexture);
                        } catch (IOException ex) {
                            // Ignore
                        }
                        mCam.startPreview();*/

                    } else {
                        ActivityCompat.requestPermissions(PrincipalActivity.this, new
                                String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
                    }

                } catch (IOException e) {
                    e.printStackTrace();
                }


            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                cameraSource.stop();
            }
        });


        barcodeDetector.setProcessor(new Detector.Processor<Barcode>() {
            @Override
            public void release() {
                // Toast.makeText(getApplicationContext(), "To prevent memory leaks barcode scanner has been stopped", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void receiveDetections(Detector.Detections<Barcode> detections) {
                final SparseArray<Barcode> barcodes = detections.getDetectedItems();
                if (barcodes.size() != 0) {


                    textCodeBar.post(new Runnable() {

                        @Override
                        public void run() {

                            /*if (barcodes.valueAt(0).email != null) {
                                //barcodeText.removeCallbacks(null);
                                barcodeData = barcodes.valueAt(0).email.address;
                                //barcodeText.setText(barcodeData);
                                toneGen1.startTone(ToneGenerator.TONE_CDMA_PIP, 150);

                                textCodeBar.setText("");
                                textCodeBar.setText(barcodeData);
                                surfaceView.setVisibility(View.GONE);
                                imageView.setVisibility(View.VISIBLE);
                                textViewDetails.setVisibility(View.VISIBLE);
                            } else {*/
                            if (barcodes.valueAt(0).displayValue != null) {
                                barcodeData = barcodes.valueAt(0).displayValue;
                                //barcodeText.setText(barcodeData);
                                toneGen1.startTone(ToneGenerator.TONE_CDMA_PIP, 150);

                                textCodeBar.setText("");
                                textCodeBar.setText(barcodeData);
                                surfaceView.setVisibility(View.GONE);
                                imageView.setVisibility(View.VISIBLE);
                                textViewDetails.setVisibility(View.VISIBLE);
                                switchCamera = true;
                            }
                        }
                    });

                }
            }
        });
    }


    @Override
    protected void onPause() {
        super.onPause();
        //cameraSource.release();
    }

    @Override
    protected void onResume() {
        super.onResume();
        //initialiseDetectorsAndSources();
    }


    private void createFile(Context context) {
        int permissionCheck = ContextCompat.checkSelfPermission(
                this, Manifest.permission.WRITE_EXTERNAL_STORAGE);
        if (permissionCheck != PackageManager.PERMISSION_GRANTED) {
            Log.i("Mensaje", "No se tiene permiso para leer.");
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 225);

        } else {
            Log.i("Mensaje", "Se tiene permiso para leer y escribir!");

            String direccion = context.getExternalFilesDir(null) + "/config.txt";
            File fich = new File(direccion);

            FileOutputStream fileOutputStream = null;
            if(!fich.exists()){
                try {
                    fich.createNewFile();
                } catch (IOException e) {
                    Log.e(TAG, "Error statusFile " + e.getMessage());
                }
            }
        }

    }

    public static String readFile(Context context){
        String direccion = context.getExternalFilesDir(null) + "/config.txt";
        StringBuilder text = new StringBuilder();

        try {
            File file = new File(direccion);
            FileInputStream fis = new FileInputStream(file);
            BufferedReader br = new BufferedReader(new InputStreamReader(fis));

            String line;
            while ((line = br.readLine()) != null) {
                text.append(line);
                //text.append('\n');
            }

            br.close();
        } catch (IOException e) {
            Log.e(TAG, "Error readFile " + e.getMessage());
        }

        return text.toString();
    }

    public static String writeFile(Context context, Sucursal s){

        String direccion = context.getExternalFilesDir(null).toString();
        String fileName = "config.txt";
        String linea = s.getId()+"";
        try {
            FileWriter out = new FileWriter(new File(direccion, fileName));
            out.write(linea);
            out.close();
        } catch (IOException e) {
            Log.e(TAG, "Error writeFile " + e.getMessage());
        }
        //TextView txt= (TextView) findViewById(R.id.textViewSucursal);
        //textViewSucursal.setText("SUCURSAL: "+s.getName());
        confAlmacen = s.getId();
        //PrincipalActivity p = null;
        //p.updateSucursal(s.getName());
        return linea;
    }


    /*@Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        //LinearLayout lo = (LinearLayout) findViewById(R.id.linear_Layout_One);
        LinearLayout lp = (LinearLayout) findViewById(R.id.linear_Layout_Principal);
        LinearLayout ld = (LinearLayout) findViewById(R.id.linear_Layout_Details);
        LinearLayout la = (LinearLayout) findViewById(R.id.linear_Layout_Available);
            // Checks the orientation of the screen
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            //change your desigen by java code
            Log.i("ORIENTATION_LANDSCAPE", "LANDSCAPE" );
            this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);

            Toast.makeText(PrincipalActivity.this, "ORIENTATION_LANDSCAPE" ,Toast.LENGTH_SHORT).show();

            lp.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams paramsd = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT, 0.2f);
            paramsd.gravity = Gravity.LEFT;
            paramsd.weight = 0.2f;
            ld.setLayoutParams(paramsd);
            ld.requestLayout();
            LinearLayout.LayoutParams paramsa = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT, 0.8f);
            paramsa.gravity = Gravity.RIGHT;
            paramsa.weight = 0.8f;
            la.setLayoutParams(paramsa);
            la.requestLayout();
            lp.requestLayout();
            //lo.addView(la);
            //lo.addView(lp);
        } else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
            //change your desigen by java code
            Log.i("ORIENTATION_PORTRAIT", "PORTRAIT" );
            this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

            Toast.makeText(PrincipalActivity.this, "ORIENTATION_PORTRAIT" ,Toast.LENGTH_SHORT).show();

            lp.setOrientation(LinearLayout.VERTICAL);
            lp.setWeightSum(2f);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            params.gravity = Gravity.CENTER;
            params.weight=1f;
            ld.setLayoutParams(params);
            la.setLayoutParams(params);

            lp.requestLayout();
            ld.requestLayout();
            la.requestLayout();
            //lo.addView(lp);
            //lo.addView(ld);
            //lo.addView(la);
        }
    }*/

    // ---------------------------------------------------------------------
    // Feature 001: puente entre la UI legacy y el nuevo ArticuloRepository.
    // ---------------------------------------------------------------------

    private void triggerQuery(String codeBar) {
        final App app = App.getInstance();
        if (app == null) {
            Log.w(TAG, "triggerQuery: App instance is null");
            renderError(QueryState.ErrorKind.PARSE_FAILURE, java.util.Collections.<String>emptyList());
            return;
        }
        // Si el campo llego vacio (p. ej. porque disabledQuerty lo limpio despues del
        // ultimo render) pero tenemos un codigo del ultimo scan exitoso, lo reusamos.
        // Si tampoco hay cache, no disparamos nada: evita la llamada con code_bar=
        // que el backend rechaza con 422.
        String effectiveCodeBar = codeBar == null ? "" : codeBar.trim();
        if (effectiveCodeBar.isEmpty() && lastCodeBar != null && !lastCodeBar.isEmpty()) {
            effectiveCodeBar = lastCodeBar;
        }
        if (effectiveCodeBar.isEmpty()) {
            Log.w(TAG, "triggerQuery: code_bar vacio y sin cache; no disparo");
            return;
        }

        final ArticuloRepository repo = app.getArticuloRepository();
        TerminalConfig cfg = app.getConfigStore().read();
        int posConfigIdDefault = cfg.getPosConfigId() == null ? -1 : cfg.getPosConfigId();
        int posConfigIdForQuery = (posConfigIdOverride != null) ? posConfigIdOverride : posConfigIdDefault;

        Integer tamOverride = (idTalla != null && idTalla > 0) ? idTalla : null;
        Integer colOverride = (idColor != null && idColor > 0) ? idColor : null;

        // Dedup: si la misma combinacion de parametros se disparo hace < 500 ms,
        // ignoramos el segundo disparo. Evita la doble consulta cuando un lector
        // de barras emite "codigo + ENTER" (fuerza TextWatcher + IME action).
        String signature = effectiveCodeBar + "|" + posConfigIdForQuery + "|" + tamOverride + "|" + colOverride;
        long now = System.currentTimeMillis();
        if (signature.equals(lastFiredSignature) && (now - lastFiredAt) < 500) {
            Log.d(TAG, "triggerQuery: dedup de consulta identica reciente");
            return;
        }
        lastFiredSignature = signature;
        lastFiredAt = now;

        QueryParams params = new QueryParams(effectiveCodeBar, posConfigIdForQuery, tamOverride, colOverride);
        Log.i(TAG, "triggerQuery: code_bar=" + effectiveCodeBar
                + " pos_config_id=" + posConfigIdForQuery
                + " idTam=" + tamOverride + " idCol=" + colOverride
                + " baseUrl=" + cfg.getBaseUrl());
        repo.consultar(params, new com.example.appservicesce.data.Callback<QueryState>() {
            @Override
            public void onResult(final QueryState state) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        updateUi(state);
                    }
                });
            }
        });
    }

    private void updateUi(QueryState state) {
        if (state instanceof QueryState.Idle) {
            Log.d(TAG, "updateUi: Idle");
            return;
        }
        if (state instanceof QueryState.Loading) {
            Log.d(TAG, "updateUi: Loading");
            return;
        }
        try {
            if (state instanceof QueryState.Result) {
                Articulo a = ((QueryState.Result) state).getArticulo();
                Log.i(TAG, "updateUi: Result artId=" + a.getArtId()
                        + " artNombre=" + a.getArtNombre()
                        + " almNombre=" + a.getAlmNombre()
                        + " disponibles=" + a.getDisponibles().size());
                renderResult(a);
            } else if (state instanceof QueryState.Error) {
                QueryState.Error err = (QueryState.Error) state;
                Log.w(TAG, "updateUi: Error kind=" + err.getKind()
                        + " missingFields=" + err.getMissingFields());
                renderError(err.getKind(), err.getMissingFields());
            }
        } catch (RuntimeException e) {
            // Defensa de superficie: cualquier excepcion al pintar no debe matar el APK.
            // Loguea el stack trace completo y renderiza un error de parseo generico.
            Log.e(TAG, "updateUi: excepcion al renderizar el estado " + state, e);
            renderError(QueryState.ErrorKind.PARSE_FAILURE, java.util.Collections.<String>emptyList());
        }
        disabledQuerty(textCodeBar);
    }

    private void renderResult(Articulo articulo) {
        lastArticulo = articulo;
        // Cachear el nombre de la sucursal para el header y refrescar.
        if (articulo.getAlmNombre() != null && !articulo.getAlmNombre().isEmpty()) {
            lastSucursalName = articulo.getAlmNombre();
            refreshTerminalHeader();
        }
        // Cachear el codigo de barras del articulo mostrado para que los botones de
        // sucursal/talla/color puedan re-consultar aun cuando el campo quede vacio.
        if (articulo.getLotCodigoBarras() != null && !articulo.getLotCodigoBarras().isEmpty()) {
            lastCodeBar = articulo.getLotCodigoBarras();
        }

        String url_image = articulo.getImageSrc();
        String href = "";
        String image = "REFERENCIAL";
        if (url_image != null && !url_image.isEmpty() && !"null".equals(url_image)) {
            href = "href='" + url_image + "'";
            image = "SHOPIFY";
        }

        double precio = articulo.getCaaPrecio() == null ? 0d : articulo.getCaaPrecio();
        double precioOferta = articulo.getCaaPrecioOferta() == null ? 0d : articulo.getCaaPrecioOferta();
        String database;
        if (precioOferta > 0) {
            database = "<font size='50'><b><strike>" + String.format("%.0f", precio) + "</b> Bs.</strike> <b>"
                    + String.format("%.0f", precioOferta) + "</b> Bs.</font><br>";
        } else {
            database = "<font size='50'><b>" + String.format("%.0f", precio) + "</b> Bs.</font><br>";
        }

        String text_1 = "<table><tbody>" +
                "<tr><td><b><font color=#444444>PRECIO:</b> <b>" + database + "</b></font></td></tr><br>" +
                "<tr><td><b><font color=#444444>ALMACEN:</font></b> " + safeUpper(articulo.getAlmNombre()) + "</td></tr><br>" +
                "<tr><td><b><font color=#444444>PROOVEEDOR:</font></b> " + safeUpper(articulo.getPveNombre()) + "</td></tr><br>" +
                "<tr><td><b><font color=#444444>MATERIAL F.:</font></b> " + safeUpper(articulo.getMafNombre()) + "</td></tr><br>" +
                "</tbody></table>";

        LinearLayout linearLayout = (LinearLayout) findViewById(R.id.linear_Layout_Details);
        if (linearLayout != null) {
            TextView textView1 = (TextView) linearLayout.findViewById(R.id.textViewDetails1);
            if (textView1 != null) {
                textView1.setTextSize(textInter);
                textView1.setText(Html.fromHtml(text_1));
                textView1.setTag(url_image);
            }

            String text_2 = "<table><tbody>" +
                    "<tr><td><b><font color=#444444>TALLA:</font></b> " + safeUpper(articulo.getTamNombre()) + "</td></tr><br>" +
                    "<tr><td><b><font color=#444444>MODELO:</font></b> " + safeUpper(articulo.getModNombre()) + "</td></tr><br>" +
                    "<tr><td><b><font color=#444444>COLOR:</font></b> " + safeUpper(articulo.getColNombre()) + "</td></tr><br>" +
                    "<tr><td><b><font color=#444444>IMAGEN:</font></b> <a target='_blank' " + href + " >" + image + "</a></td></tr><br>" +
                    "<tr><td><b><font color=#444444>REFERENCIA:</font></b> " + nullToEmpty(articulo.getArtNombre()) + "</td></tr><br>" +
                    "</tbody></table>";
            TextView textView2 = (TextView) linearLayout.findViewById(R.id.textViewDetails2);
            if (textView2 != null) {
                textView2.setTextSize(textInter);
                textView2.setText(Html.fromHtml(text_2));
            }
        }

        if (imageView != null) {
            String newImageUrl = (url_image == null || url_image.isEmpty() || "null".equals(url_image))
                    ? null : url_image;
            Log.i(TAG, "renderResult: image_src=" + newImageUrl + " (anterior=" + lastImageUrl + ")");
            boolean imageChanged = !java.util.Objects.equals(newImageUrl, lastImageUrl);
            if (!imageChanged) {
                // Mismo articulo / misma imagen (p. ej. cambio de sucursal o talla).
                // Dejamos la imagen actual intacta: nada de placeholder ni re-download.
                Log.d(TAG, "renderResult: image_src sin cambios, no recargo");
            } else if (newImageUrl == null) {
                // La nueva disponibilidad no trae imagen: blanqueamos.
                imageView.setImageResource(R.drawable.ic_menu_camera);
                lastImageUrl = null;
                Log.i(TAG, "renderResult: sin image_src, mantengo placeholder");
            } else {
                // Cambio real de imagen: placeholder + descarga en paralelo. El resto
                // del render (textos, botones) no espera a esta AsyncTask.
                imageView.setImageResource(R.drawable.ic_menu_camera);
                lastImageUrl = newImageUrl;
                final String urlFinal = newImageUrl;
                // Mismo token Bearer que el endpoint principal (Sanctum).
                final String bearer = App.getInstance() == null ? null
                        : App.getInstance().getConfigStore().read().getToken();
                Log.i(TAG, "renderResult: cargando imagen remota " + urlFinal);
                new ImageLoadTask(urlFinal, imageView, bearer).execute();
            }
        }

        List<Shoes> listShoes = new ArrayList<Shoes>();
        for (Disponibilidad d : articulo.getDisponibles()) {
            Shoes s = new Shoes(
                    d.getAlmId() == null ? 0 : d.getAlmId(),
                    d.getAlmNombre() == null ? "" : d.getAlmNombre(),
                    d.getTamId() == null ? 0 : d.getTamId(),
                    d.getTamNombre() == null ? "" : d.getTamNombre(),
                    d.getColId() == null ? 0 : d.getColId(),
                    d.getColNombre() == null ? "" : d.getColNombre(),
                    d.getLotCodigoBarras() == null ? "" : d.getLotCodigoBarras(),
                    d.getPosConfigId());
            listShoes.add(s);
        }

        deleteButtons();
        createButtons(listShoes, textCodeBar);

        // Resaltar visualmente la sucursal del resultado SIN re-disparar la consulta.
        // El button.callOnClick() que estaba antes ejecutaba el click handler, que
        // ahora llama a triggerQuery(), generando un loop infinito (render -> click
        // programatico -> re-query -> render -> ...). En su lugar, actualizamos el
        // estado interno y el filtrado visual a mano.
        // IMPORTANT: enabledButtons() asume que existe un boton para el almId, lo
        // que solo es cierto cuando createButtons() lo creo. Si no hay
        // disponibilidades, no hay botones y la llamada crashea con NPE. Por eso
        // solo invocamos cuando la lista no esta vacia.
        Integer almId = articulo.getAlmId();
        if (almId != null && !listShoes.isEmpty()) {
            idAlmacen = almId;
            enabledButtons(listShoes, almId, -1, -1);
        }
    }

    private void renderError(final QueryState.ErrorKind kind, java.util.List<String> missingFields) {
        String msg;
        switch (kind) {
            case ARTICLE_NOT_FOUND:
                msg = getString(R.string.error_article_not_found);
                break;
            case NETWORK_FAILURE:
                msg = getString(R.string.error_network_failure);
                break;
            case AUTHENTICATION_REJECTED:
                msg = getString(R.string.error_authentication_rejected);
                break;
            case BACKEND_UNAVAILABLE:
                msg = getString(R.string.error_backend_unavailable);
                break;
            case CONFIGURATION_INCOMPLETE:
                String fields = missingFields == null || missingFields.isEmpty()
                        ? "base_url, bearer_token, pos_config_id"
                        : TextUtils.join(", ", missingFields);
                msg = getString(R.string.error_configuration_incomplete, fields);
                break;
            case PARSE_FAILURE:
            default:
                msg = getString(R.string.error_parse_failure);
                break;
        }
        LinearLayout linearLayout = (LinearLayout) findViewById(R.id.linear_Layout_Details);
        if (linearLayout != null) {
            TextView textView1 = (TextView) linearLayout.findViewById(R.id.textViewDetails1);
            if (textView1 != null) {
                textView1.setTextSize(textInter);
                textView1.setText(msg);
                // Para CONFIGURATION_INCOMPLETE y AUTHENTICATION_REJECTED, el mensaje
                // abre directamente ActivityConfig al ser tocado (FR-014).
                if (kind == QueryState.ErrorKind.CONFIGURATION_INCOMPLETE
                        || kind == QueryState.ErrorKind.AUTHENTICATION_REJECTED) {
                    textView1.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            startActivity(new Intent(getApplicationContext(), ActivityConfig.class));
                        }
                    });
                } else {
                    textView1.setOnClickListener(null);
                }
            }
            TextView textView2 = (TextView) linearLayout.findViewById(R.id.textViewDetails2);
            if (textView2 != null) {
                textView2.setText("");
            }
        }
        deleteButtons();
    }

    private static String safeUpper(String s) {
        return s == null ? "" : s.toUpperCase();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    /**
     * Mapea un nombre de color (posiblemente "fantasia", p. ej. "Azul Rey",
     * "Rosa Pastel", "Verde Oliva") a un indice en la paleta base pasada. Hace
     * primero match exacto normalizado y despues busca cada color base como
     * palabra dentro del nombre. Devuelve -1 si no hay match razonable.
     */
    static int findColorIndex(String[] palette, String name) {
        String n = normalizeColorName(name);
        if (n.isEmpty()) return -1;
        // Pase 1: match exacto normalizado.
        for (int i = 0; i < palette.length; i++) {
            if (n.equals(normalizeColorName(palette[i]))) return i;
        }
        // Pase 2: color base como palabra (prefijo, sufijo, o bordeada por espacios).
        for (int i = 0; i < palette.length; i++) {
            String p = normalizeColorName(palette[i]);
            if (p.isEmpty()) continue;
            if (n.startsWith(p + " ")
                    || n.endsWith(" " + p)
                    || n.contains(" " + p + " ")) {
                return i;
            }
        }
        // Pase 3: contiene (ultimo recurso, para "verdoso" -> "verde", etc.).
        for (int i = 0; i < palette.length; i++) {
            String p = normalizeColorName(palette[i]);
            if (p.isEmpty()) continue;
            if (n.contains(p)) return i;
        }
        return -1;
    }

    private static String normalizeColorName(String s) {
        if (s == null) return "";
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return n.toLowerCase().trim();
    }

}