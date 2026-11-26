package com.example.appservicesce.data;

/**
 * Callback sencillo para operaciones asincronicas. Se entrega en el hilo principal.
 */
public interface Callback<T> {
    void onResult(T value);
}
