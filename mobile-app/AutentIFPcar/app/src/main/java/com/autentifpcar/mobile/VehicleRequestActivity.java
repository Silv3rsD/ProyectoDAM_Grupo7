package com.autentifpcar.mobile;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Locale;

import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.util.ArrayList;
import java.util.List;

public class VehicleRequestActivity extends ComponentActivity {

    private EditText plateInput;
    private EditText vinInput;
    private EditText brandInput;
    private EditText modelInput;
    private EditText yearInput;
    private EditText mileageInput;
    private EditText notesInput;

    private Button reviewButton;

    // Referencias a los documentos seleccionados.
    private final ArrayList<Uri> selectedDocuments = new ArrayList<>();

    private static final String DOCUMENTS_STATE = "selected_documents";

    private ActivityResultLauncher<String[]> documentPicker;

    private TextView documentsStatus;
    private Button removeDocumentsButton;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Registramos el selector de documentos de Android.
        documentPicker = registerForActivityResult(
                new ActivityResultContracts.OpenMultipleDocuments(),
                new ActivityResultCallback<List<Uri>>() {

                    @Override
                    public void onActivityResult(List<Uri> uris) {

                        // Si el usuario cancela, no añadimos nada.
                        if (uris == null || uris.isEmpty()) {
                            return;
                        }

                        // Añadimos los documentos sin duplicados.
                        for (Uri uri : uris) {

                            if (uri != null && !selectedDocuments.contains(uri)) {
                                selectedDocuments.add(uri);
                            }
                        }

                        updateDocumentsStatus();
                    }
                }
        );

        // Esta pantalla requiere una sesión iniciada.
        if (!SessionManager.getInstance().isLoggedIn()) {
            Toast.makeText(
                    this,
                    R.string.session_not_logged_in,
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        setContentView(R.layout.activity_vehicle_request);

        // Relacionamos los campos con el XML.
        plateInput = findViewById(R.id.request_plate);
        vinInput = findViewById(R.id.request_vin);
        brandInput = findViewById(R.id.request_brand);
        modelInput = findViewById(R.id.request_model);
        yearInput = findViewById(R.id.request_year);
        mileageInput = findViewById(R.id.request_mileage);
        notesInput = findViewById(R.id.request_notes);

        reviewButton = findViewById(R.id.request_review_button);

        reviewButton.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {
                reviewVehicle();
            }
        });

        // Elementos de la sección de documentos.
        Button attachButton = findViewById(R.id.request_attach_button);

        documentsStatus = findViewById(R.id.request_documents_status);

        removeDocumentsButton = findViewById(
                R.id.request_remove_documents_button
        );

        // Recuperamos las referencias si la pantalla se recrea.
        if (savedInstanceState != null) {

            ArrayList<String> savedUris =
                    savedInstanceState.getStringArrayList(DOCUMENTS_STATE);

            if (savedUris != null) {

                for (String savedUri : savedUris) {
                    selectedDocuments.add(Uri.parse(savedUri));
                }
            }
        }

        updateDocumentsStatus();

        // Abrir el selector de Android.
        attachButton.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {

                documentPicker.launch(new String[]{
                        "application/pdf",
                        "image/jpeg",
                        "image/png"
                });
            }
        });

        // Quitar todos los documentos seleccionados.
        removeDocumentsButton.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {

                selectedDocuments.clear();
                updateDocumentsStatus();
            }
        });

    }

    // Actualizamos la información visible del formulario.
    private void updateDocumentsStatus() {

        documentsStatus.setText(getDocumentsSummary());

        if (selectedDocuments.isEmpty()) {
            removeDocumentsButton.setVisibility(View.GONE);
        } else {
            removeDocumentsButton.setVisibility(View.VISIBLE);
        }
    }

    // Preparamos el listado de documentos.
    private String getDocumentsSummary() {

        if (selectedDocuments.isEmpty()) {
            return getString(R.string.request_no_documents);
        }

        StringBuilder summary = new StringBuilder();

        summary.append(
                getString(
                        R.string.request_selected_count,
                        selectedDocuments.size()
                )
        );

        for (Uri uri : selectedDocuments) {

            summary.append("\n• ");
            summary.append(getDocumentName(uri));
        }

        return summary.toString();
    }

    // Obtenemos el nombre que muestra Android.
    private String getDocumentName(Uri uri) {

        try (Cursor cursor = getContentResolver().query(
                uri,
                new String[]{OpenableColumns.DISPLAY_NAME},
                null,
                null,
                null
        )) {

            if (cursor != null && cursor.moveToFirst()) {

                int index = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                );

                if (index >= 0) {

                    String name = cursor.getString(index);

                    if (name != null && !name.isEmpty()) {
                        return name;
                    }
                }
            }

        } catch (SecurityException error) {
            // Si Android no permite leer el nombre,
            // mostramos un nombre genérico.
        }

        return getString(R.string.request_document_unnamed);
    }

    // Conservamos la selección durante una recreación de la pantalla, por ejemplo, al girar el móvil.
    @Override
    protected void onSaveInstanceState(Bundle outState) {

        ArrayList<String> savedUris = new ArrayList<>();

        for (Uri uri : selectedDocuments) {
            savedUris.add(uri.toString());
        }

        outState.putStringArrayList(DOCUMENTS_STATE, savedUris);

        super.onSaveInstanceState(outState);
    }

    private void reviewVehicle() {

        // Recogemos los datos del formulario.
        String plate = MainActivity.normalizePlate( plateInput.getText().toString());

        String vin = vinInput.getText().toString().trim().toUpperCase(Locale.ROOT);

        String brand = brandInput.getText().toString().trim();
        String model = modelInput.getText().toString().trim();
        String yearText = yearInput.getText().toString().trim();
        String mileageText = mileageInput.getText().toString().trim();
        String notes = notesInput.getText().toString().trim();

        // Validamos la matrícula igual que en el buscador.
        if (!MainActivity.isValidPlate(plate)) {
            plateInput.setError(getString(R.string.invalid_plate));
            plateInput.requestFocus();
            return;
        }

        // Validamos que el VIN tenga 17 caracteres permitidos.
        if (!vin.matches("[A-HJ-NPR-Z0-9]{17}")) {
            vinInput.setError(getString(R.string.request_vin_invalid));
            vinInput.requestFocus();
            return;
        }

        if (brand.isEmpty()) {
            brandInput.setError(getString(R.string.request_brand_required));
            brandInput.requestFocus();
            return;
        }

        if (model.isEmpty()) {
            modelInput.setError(getString(R.string.request_model_required));
            modelInput.requestFocus();
            return;
        }

        // Comprobamos el año.
        int year;

        try {
            year = Integer.parseInt(yearText);
        } catch (NumberFormatException error) {
            yearInput.setError(getString(R.string.request_year_invalid));
            yearInput.requestFocus();
            return;
        }

        int currentYear = Calendar.getInstance().get(Calendar.YEAR);

        if (year < 1901 || year > currentYear + 1) {
            yearInput.setError(getString(R.string.request_year_invalid));
            yearInput.requestFocus();
            return;
        }

        // Comprobamos el kilometraje.
        int mileage;

        try {
            mileage = Integer.parseInt(mileageText);
        } catch (NumberFormatException error) {
            mileageInput.setError(
                    getString(R.string.request_mileage_invalid)
            );
            mileageInput.requestFocus();
            return;
        }

        if (mileage < 0) {
            mileageInput.setError(
                    getString(R.string.request_mileage_invalid)
            );
            mileageInput.requestFocus();
            return;
        }

        // Normalizamos los campos visibles.
        plateInput.setText(plate);
        vinInput.setText(vin);

        if (notes.isEmpty()) {
            notes = getString(R.string.request_no_notes);
        }

        // Preparamos el resumen para el usuario.
        String summary = getString(
                R.string.request_summary,
                plate,
                vin,
                brand,
                model,
                year,
                mileage,
                notes
        );


        // Mostramos los datos del vehículo y la documentación elegida.
        new AlertDialog.Builder(this)
                .setTitle(R.string.request_review_title)
                .setMessage(
                        summary
                                + "\n\n"
                                + getDocumentsSummary()
                                + "\n\n"
                                + getString(R.string.request_not_sent)
                )
                .setPositiveButton(android.R.string.ok, null)
                .show();

    }
}
