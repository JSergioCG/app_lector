package com.example.appservicesce;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.util.Base64;
import android.util.Log;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Descarga una imagen remota en segundo plano y la pinta en un ImageView.
 *
 * <p>Si el endpoint vive detras del mismo Sanctum que el resto de api_odoo (feature
 * 001), hay que pasar el token Bearer en el constructor para que no responda 401.
 * El backend actual devuelve el contenido como texto Base64 (el Content-Type suele
 * ser text/plain o application/json), asi que primero intentamos decodificar como
 * Base64 y si falla volvemos a tratar los bytes como imagen binaria directa.
 */
public class ImageLoadTask extends AsyncTask<Void, Void, Bitmap> {

    private static final String TAG = "ImageLoadTask";

    private final String url;
    private final ImageView imageView;
    private final String bearerToken;

    public ImageLoadTask(String url, ImageView imageView) {
        this(url, imageView, null);
    }

    public ImageLoadTask(String url, ImageView imageView, String bearerToken) {
        this.url = url;
        this.imageView = imageView;
        this.bearerToken = bearerToken;
    }

    @Override
    protected Bitmap doInBackground(Void... params) {
        HttpURLConnection connection = null;
        try {
            URL urlConnection = new URL(url);
            connection = (HttpURLConnection) urlConnection.openConnection();
            connection.setDoInput(true);
            if (bearerToken != null && !bearerToken.isEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer " + bearerToken);
            }
            connection.setRequestProperty("Accept", "image/*, application/octet-stream, text/plain");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);
            connection.connect();

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                Log.w(TAG, "HTTP " + status + " cargando imagen " + url);
                return null;
            }

            byte[] rawBytes = readAll(connection.getInputStream());
            Log.i(TAG, "respuesta " + rawBytes.length + " bytes, Content-Type=" + connection.getContentType());

            Bitmap bitmap = tryDecodeAsBase64(rawBytes);
            if (bitmap == null) {
                bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.length);
            }
            if (bitmap == null) {
                Log.w(TAG, "No pude decodificar la imagen (ni Base64 ni binario) desde " + url);
            } else {
                Log.i(TAG, "imagen cargada " + bitmap.getWidth() + "x" + bitmap.getHeight() + " desde " + url);
            }
            return bitmap;
        } catch (Exception e) {
            Log.w(TAG, "Error cargando imagen " + url, e);
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static byte[] readAll(InputStream input) throws java.io.IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[8192];
        int nRead;
        while ((nRead = input.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        return buffer.toByteArray();
    }

    private static Bitmap tryDecodeAsBase64(byte[] rawBytes) {
        try {
            String asString = new String(rawBytes, StandardCharsets.UTF_8).trim();
            // Si el backend envuelve el Base64 en comillas JSON (p. ej. respuesta tipo
            // "UklGR..."), las sacamos antes de decodificar.
            if (asString.length() >= 2
                    && asString.charAt(0) == '"'
                    && asString.charAt(asString.length() - 1) == '"') {
                asString = asString.substring(1, asString.length() - 1);
            }
            // Heuristica barata para decidir si parece Base64: solo caracteres validos
            // y longitud multiplo de 4 (admite padding con '='). Si no cumple, caemos
            // al decode binario sin loguear como error.
            if (!looksLikeBase64(asString)) {
                return null;
            }
            byte[] decoded = Base64.decode(asString, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
        } catch (IllegalArgumentException | OutOfMemoryError e) {
            return null;
        }
    }

    private static boolean looksLikeBase64(String s) {
        if (s == null || s.length() < 32) return false;
        int checkedChars = Math.min(s.length(), 1024);
        for (int i = 0; i < checkedChars; i++) {
            char c = s.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z')
                    || (c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9')
                    || c == '+' || c == '/' || c == '=' || c == '\n' || c == '\r';
            if (!ok) return false;
        }
        return true;
    }

    @Override
    protected void onPostExecute(Bitmap result) {
        super.onPostExecute(result);
        if (result != null && imageView != null) {
            imageView.setImageBitmap(result);
        }
    }
}
