package com.example.tl01e0010;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MainActivity extends AppCompatActivity {

    private Spinner spinner;
    private EditText nombre, telefono, nota;
    private Button btnsalvar, btnListar;
    private ImageView imageView;
    private byte[] imagenByte;
    private int idActualizar = -1;
    private boolean esActualizacion = false;

    private static final int REQUEST_CAMERA_PERMISSION = 100;
    private static final int REQUEST_TAKE_PHOTO = 101;
    private static final int REQUEST_PICK_IMAGE = 102;

    private final String regexNombre = "^[a-zA-ZñÑáéíóúÁÉÍÓÚ ]+$";
    private final String regexTelefono = "^[0-9]{8,12}$";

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

        spinner = findViewById(R.id.spinner);
        nombre = findViewById(R.id.nombre);
        telefono = findViewById(R.id.telefono1);
        nota = findViewById(R.id.nota);
        btnsalvar = findViewById(R.id.btnsalvarcontactos);
        btnListar = findViewById(R.id.btncontactosalvado);
        imageView = findViewById(R.id.imageView);

        imageView.setImageResource(android.R.drawable.ic_menu_camera);

        verificarDatosActualizar();

        imageView.setOnClickListener(v -> mostrarOpcionesImagen());

        btnsalvar.setOnClickListener(v -> {
            if (esActualizacion) {
                actualizarContacto();
            } else {
                salvarContacto();
            }
        });

        btnListar.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ListaContactosActivity.class);
            startActivity(intent);
        });
    }

    private void verificarDatosActualizar() {
        Intent intent = getIntent();
        if (intent.hasExtra("esActualizacion")) {
            esActualizacion = true;
            idActualizar = intent.getIntExtra("id", -1);
            nombre.setText(intent.getStringExtra("nombres"));
            telefono.setText(intent.getStringExtra("telefono"));
            nota.setText(intent.getStringExtra("nota"));
            
            String pais = intent.getStringExtra("pais");
            // Intentamos seleccionar el país en el spinner
            for (int i = 0; i < spinner.getCount(); i++) {
                if (spinner.getItemAtPosition(i).toString().equals(pais)) {
                    spinner.setSelection(i);
                    break;
                }
            }

            imagenByte = intent.getByteArrayExtra("imagen");
            if (imagenByte != null) {
                Bitmap bitmap = BitmapFactory.decodeByteArray(imagenByte, 0, imagenByte.length);
                imageView.setImageBitmap(bitmap);
            }
            
            btnsalvar.setText("Actualizar Contacto");
        }
    }

    private void actualizarContacto() {
        if (validarCampos()) {
            SQLiteConexion helper = new SQLiteConexion(this);
            SQLiteDatabase db = helper.getWritableDatabase();

            ContentValues values = new ContentValues();
            values.put(SQLiteConexion.COLUMN_PAIS, spinner.getSelectedItem().toString());
            values.put(SQLiteConexion.COLUMN_NOMBRES, nombre.getText().toString());
            values.put(SQLiteConexion.COLUMN_TELEFONO, telefono.getText().toString());
            values.put(SQLiteConexion.COLUMN_NOTA, nota.getText().toString());
            values.put(SQLiteConexion.COLUMN_IMAGEN, imagenByte);

            int result = db.update(SQLiteConexion.TABLE_CONTACTOS, values, SQLiteConexion.COLUMN_ID + "=?", new String[]{String.valueOf(idActualizar)});
            db.close();

            if (result > 0) {
                Toast.makeText(this, "Contacto actualizado", Toast.LENGTH_SHORT).show();
                esActualizacion = false;
                idActualizar = -1;
                btnsalvar.setText("Salvar Contacto");
                limpiarCampos();
            } else {
                Toast.makeText(this, "Error al actualizar", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private boolean validarCampos() {
        String txtNombre = nombre.getText().toString().trim();
        String txtTelefono = telefono.getText().toString().trim();
        String txtNota = nota.getText().toString().trim();

        if (spinner.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Debe seleccionar un país", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtNombre.isEmpty() || !txtNombre.matches(regexNombre)) {
            nombre.setError("Nombre inválido");
            return false;
        }
        if (txtTelefono.isEmpty() || !txtTelefono.matches(regexTelefono)) {
            telefono.setError("Teléfono inválido");
            return false;
        }
        if (txtNota.isEmpty()) {
            nota.setError("Debe ingresar una nota");
            return false;
        }
        // La foto ya no es obligatoria
        return true;
    }

    private void mostrarOpcionesImagen() {
        String[] opciones = {"Tomar Foto", "Seleccionar de Galería"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Seleccionar Imagen");
        builder.setItems(opciones, (dialog, which) -> {
            if (which == 0) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
                } else {
                    abrirCamara();
                }
            } else {
                abrirGaleria();
            }
        });
        builder.show();
    }

    private void abrirCamara() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        startActivityForResult(intent, REQUEST_TAKE_PHOTO);
    }

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_PICK_IMAGE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                abrirCamara();
            } else {
                Toast.makeText(this, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            Bitmap bitmap = null;
            if (requestCode == REQUEST_TAKE_PHOTO) {
                bitmap = (Bitmap) data.getExtras().get("data");
            } else if (requestCode == REQUEST_PICK_IMAGE) {
                Uri imageUri = data.getData();
                try {
                    InputStream inputStream = getContentResolver().openInputStream(imageUri);
                    bitmap = BitmapFactory.decodeStream(inputStream);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            if (bitmap != null) {
                Bitmap resizedBitmap = resizeBitmap(bitmap, 500); // Max 500px
                imageView.setImageBitmap(resizedBitmap);
                imagenByte = bitmapToByteArray(resizedBitmap);
            }
        }
    }

    private Bitmap resizeBitmap(Bitmap source, int maxLength) {
        int width = source.getWidth();
        int height = source.getHeight();
        float aspectRatio = (float) width / (float) height;
        int newWidth, newHeight;

        if (width > height) {
            newWidth = maxLength;
            newHeight = Math.round(maxLength / aspectRatio);
        } else {
            newHeight = maxLength;
            newWidth = Math.round(maxLength * aspectRatio);
        }

        return Bitmap.createScaledBitmap(source, newWidth, newHeight, false);
    }

    private byte[] bitmapToByteArray(Bitmap bitmap) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, stream);
        return stream.toByteArray();
    }

    private void salvarContacto() {
        if (validarCampos()) {
            SQLiteConexion helper = new SQLiteConexion(this);
            SQLiteDatabase db = helper.getWritableDatabase();

            ContentValues values = new ContentValues();
            values.put(SQLiteConexion.COLUMN_PAIS, spinner.getSelectedItem().toString());
            values.put(SQLiteConexion.COLUMN_NOMBRES, nombre.getText().toString());
            values.put(SQLiteConexion.COLUMN_TELEFONO, telefono.getText().toString());
            values.put(SQLiteConexion.COLUMN_NOTA, nota.getText().toString());
            values.put(SQLiteConexion.COLUMN_IMAGEN, imagenByte);

            long id = db.insert(SQLiteConexion.TABLE_CONTACTOS, null, values);
            db.close();

            if (id != -1) {
                Toast.makeText(this, "Contacto guardado correctamente", Toast.LENGTH_SHORT).show();
                limpiarCampos();
            } else {
                Toast.makeText(this, "Error al guardar el contacto", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void limpiarCampos() {
        spinner.setSelection(0);
        nombre.setText("");
        telefono.setText("");
        nota.setText("");
        nombre.setError(null);
        telefono.setError(null);
        nota.setError(null);
        imageView.setImageResource(android.R.drawable.ic_menu_camera);
        imagenByte = null;
    }
}
