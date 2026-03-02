package com.example.tl01e0010;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ListaContactosActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private Contactos_Adaptador adapter;
    private List<Contactos> listaContactos;
    private List<Contactos> listaFiltrada;
    private SQLiteConexion helper;
    private Contactos contactoSeleccionado = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_contactos);

        recyclerView = findViewById(R.id.recyclerView);
        EditText txtBuscar = findViewById(R.id.txtBuscar);
        Button btnAtras = findViewById(R.id.btnAtras);
        Button btnCompartir = findViewById(R.id.btnCompartir);
        Button btnVerImagen = findViewById(R.id.btnVerImagen);
        Button btnEliminar = findViewById(R.id.btnEliminar);
        Button btnActualizar = findViewById(R.id.btnActualizar);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        helper = new SQLiteConexion(this);
        cargarLista();

        btnAtras.setOnClickListener(v -> finish());

        txtBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrar(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnCompartir.setOnClickListener(v -> {
            if (contactoSeleccionado != null) compartirContacto(contactoSeleccionado);
            else Toast.makeText(this, "Seleccione un contacto", Toast.LENGTH_SHORT).show();
        });

        btnVerImagen.setOnClickListener(v -> {
            if (contactoSeleccionado != null) verImagen(contactoSeleccionado);
            else Toast.makeText(this, "Seleccione un contacto", Toast.LENGTH_SHORT).show();
        });

        btnEliminar.setOnClickListener(v -> {
            if (contactoSeleccionado != null) confirmarEliminar(contactoSeleccionado);
            else Toast.makeText(this, "Seleccione un contacto", Toast.LENGTH_SHORT).show();
        });

        btnActualizar.setOnClickListener(v -> {
            if (contactoSeleccionado != null) enviarAActualizar(contactoSeleccionado);
            else Toast.makeText(this, "Seleccione un contacto", Toast.LENGTH_SHORT).show();
        });
    }

    private void cargarLista() {
        listaContactos = obtenerContactos();
        listaFiltrada = new ArrayList<>(listaContactos);
        adapter = new Contactos_Adaptador(listaFiltrada);
        
        adapter.setOnItemClickListener(contacto -> {
            contactoSeleccionado = contacto;
            mostrarDialogoLlamada(contacto);
        });
        
        recyclerView.setAdapter(adapter);
    }

    private void filtrar(String texto) {
        listaFiltrada.clear();
        for (Contactos c : listaContactos) {
            if (c.getNombres().toLowerCase().contains(texto.toLowerCase())) {
                listaFiltrada.add(c);
            }
        }
        adapter.notifyDataSetChanged();
        contactoSeleccionado = null;
    }

    private void mostrarDialogoLlamada(Contactos contacto) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Acción");
        builder.setMessage("Desea llamar a " + contacto.getNombres() + "?");
        builder.setPositiveButton("Yes", (dialog, which) -> {
            // Abrir la pantalla de llamada diseñada
            Intent intent = new Intent(this, LlamadaActivity.class);
            intent.putExtra("telefono", contacto.getTelefono());
            startActivity(intent);
        });
        builder.setNegativeButton("No", null);
        builder.show();
    }

    private void verImagen(Contactos contacto) {
        byte[] imagen = obtenerImagenDeDB(contacto.getId());
        if (imagen == null) {
            Toast.makeText(this, "No hay imagen guardada", Toast.LENGTH_SHORT).show();
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        ImageView imageView = new ImageView(this);
        Bitmap bitmap = BitmapFactory.decodeByteArray(imagen, 0, imagen.length);
        imageView.setImageBitmap(bitmap);
        imageView.setPadding(30, 30, 30, 30);
        builder.setView(imageView);
        builder.setPositiveButton("Cerrar", null);
        builder.show();
    }

    private byte[] obtenerImagenDeDB(int id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        byte[] imagen = null;
        Cursor cursor = db.rawQuery("SELECT " + SQLiteConexion.COLUMN_IMAGEN + " FROM " + SQLiteConexion.TABLE_CONTACTOS + " WHERE " + SQLiteConexion.COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        if (cursor.moveToFirst()) {
            imagen = cursor.getBlob(0);
        }
        cursor.close();
        db.close();
        return imagen;
    }

    private void compartirContacto(Contactos contacto) {
        String info = "Nombre: " + contacto.getNombres() + "\nTel: " + contacto.getTelefono();
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, info);
        startActivity(Intent.createChooser(intent, "Compartir con:"));
    }

    private void enviarAActualizar(Contactos contacto) {
        byte[] imagen = obtenerImagenDeDB(contacto.getId());
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("id", contacto.getId());
        intent.putExtra("pais", contacto.getPais());
        intent.putExtra("nombres", contacto.getNombres());
        intent.putExtra("telefono", contacto.getTelefono());
        intent.putExtra("nota", contacto.getNota());
        intent.putExtra("imagen", imagen);
        intent.putExtra("esActualizacion", true);
        startActivity(intent);
        finish();
    }

    private void confirmarEliminar(Contactos contacto) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar")
                .setMessage("¿Está seguro de eliminar a " + contacto.getNombres() + "?")
                .setPositiveButton("Sí", (dialog, which) -> {
                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.delete(SQLiteConexion.TABLE_CONTACTOS, "id=?", new String[]{String.valueOf(contacto.getId())});
                    db.close();
                    cargarLista();
                    contactoSeleccionado = null;
                    Toast.makeText(this, "Contacto eliminado", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private List<Contactos> obtenerContactos() {
        List<Contactos> lista = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, pais, nombres, telefono, nota FROM " + SQLiteConexion.TABLE_CONTACTOS, null);
        if (cursor.moveToFirst()) {
            do {
                Contactos c = new Contactos();
                c.setId(cursor.getInt(0));
                c.setPais(cursor.getString(1));
                c.setNombres(cursor.getString(2));
                c.setTelefono(cursor.getString(3));
                c.setNota(cursor.getString(4));
                lista.add(c);
            } while (cursor.moveToNext());
        }
        cursor.close();
        db.close();
        return lista;
    }
}
