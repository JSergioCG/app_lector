package com.example.appservicesce;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.util.Log;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Descarga una imagen remota en segundo plano y la pinta en un ImageView.
 *
 * <p>Si el endpoint vive detras del mismo Sanctum que el resto de api_odoo (feature
 * 001), hay que pasar el token Bearer en el constructor para que no responda 401.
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
            connection.setRequestProperty("Accept", "image/*");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.connect();

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                Log.w(TAG, "HTTP " + status + " cargando imagen " + url);
                return null;
            }
            InputStream input = connection.getInputStream();
            Bitmap bitmap = BitmapFactory.decodeStream(input);
            if (bitmap == null) {
                Log.w(TAG, "BitmapFactory devolvio null para " + url);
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

    @Override
    protected void onPostExecute(Bitmap result) {
        super.onPostExecute(result);
        if (result != null && imageView != null) {
            imageView.setImageBitmap(result);
        }
    }
}
