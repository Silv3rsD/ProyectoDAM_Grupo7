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

import android.content.DialogInterface;

import com.autentifpcar.mobile.api.VehicleRequestApi;

import org.json.JSONException;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class VehicleRequestActivity extends ComponentActivity {

    private EditText plateInput;
    private EditText vinInput;
    private EditText brandInput;
    private EditText modelInput;
    private EditText yearInput;
    private EditText mileageInput;
    private EditText notesInput;

    private Button reviewButton;

    // Peticiones al backend oficial.
    private VehicleRequestApi requestApi;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Estado de envío.
    private boolean sending = false;
    private boolean uncertainCreation = false;

    private volatile String createdVin;
    private volatile String reviewStatus;
    private volatile int uploadedCount = 0;

    // Referencia al botón para desactivarlo mientras enviamos.
    private Button attachButton;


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

        requestApi = new VehicleRequestApi( getString(R.string.api_base_url), getContentResolver());

        // Relacionamos los campos con el XML.
        plateInput = findViewById(R.id.request_plate);
        vinInput = findViewById(R.id.request_vin);
        brandInput = findViewById(R.id.request_brand);
        modelInput = findViewById(R.id.request_model);
        yearInput = findViewById(R.id.request_year);
        mileageInput = findViewById(R.id.request_mileage);
        notesInput = findViewById(R.id.request_notes);

        //Actualmente backend no dispone para almacenar observaciones.
        notesInput.setVisibility(View.GONE);

        reviewButton = findViewById(R.id.request_review_button);

        reviewButton.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {
                reviewVehicle();
            }
        });

        // Elementos de la sección de documentos.
        attachButton = findViewById(R.id.request_attach_button);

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

        if (sending || createdVin != null || uncertainCreation) {
            return;
        }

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

        if (selectedDocuments.size() > 3) {

            new AlertDialog.Builder(this).setMessage(R.string.official_too_many).setPositiveButton(android.R.string.ok, null).show();

            return;
        }

// Copiamos la selección para que no cambie durante el envío.
        final ArrayList<Uri> documents =
                new ArrayList<>(selectedDocuments);

// El backend oficial no dispone todavía de observaciones.
        String summary = getString(
                R.string.request_summary,
                plate,
                vin,
                brand,
                model,
                year,
                mileage,
                getString(R.string.official_notes_not_supported)
        );

        new AlertDialog.Builder(this)
                .setTitle(R.string.request_review_title)
                .setMessage(
                        summary
                                + "\n\n"
                                + getDocumentsSummary()
                                + "\n\n"
                                + getString(R.string.official_send_notice)
                )
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(
                        R.string.official_send_button,
                        new DialogInterface.OnClickListener() {

                            @Override
                            public void onClick(
                                    DialogInterface dialog,
                                    int which
                            ) {

                                sendVehicle(
                                        plate,
                                        vin,
                                        brand,
                                        model,
                                        year,
                                        mileage,
                                        documents
                                );
                            }
                        }
                )
                .show();
    }


    private void sendVehicle(
            final String plate,
            final String vin,
            final String brand,
            final String model,
            final int year,
            final int mileage,
            final List<Uri> documents
    ) {

        if (sending || createdVin != null || uncertainCreation) {
            return;
        }

        final String token =
                SessionManager.getInstance().getToken();

        if (token == null || token.isEmpty()) {

            Toast.makeText(
                    this,
                    R.string.session_not_logged_in,
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        sending = true;
        reviewButton.setEnabled(false);
        attachButton.setEnabled(false);
        removeDocumentsButton.setEnabled(false);
        reviewButton.setText(R.string.official_sending);

        executor.execute(new Runnable() {

            @Override
            public void run() {

                boolean createStarted = false;

                try {

                    // Comprobamos todos los archivos antes del POST.
                    requestApi.validateDocuments(documents);

                    // Primero creamos el vehículo.
                    createStarted = true;

                    VehicleRequestApi.CreateResult result =
                            requestApi.createVehicle(
                                    token,
                                    plate,
                                    vin,
                                    brand,
                                    model,
                                    year,
                                    mileage
                            );

                    createdVin = result.getVin();
                    reviewStatus = result.getReviewStatus();

                    // Después enviamos sus documentos.
                    for (Uri document : documents) {

                        requestApi.uploadDocument(
                                token,
                                createdVin,
                                document
                        );

                        uploadedCount++;
                    }

                    showSendSuccess(token);

                } catch (VehicleRequestApi.HttpException error) {

                    int code = error.getStatusCode();

                    boolean uncertain = createStarted
                            && (code == 408 || code == 409 || code >= 500);

                    showSendError(
                            token,
                            "Error HTTP: " + code,
                            uncertain,
                            documents.size()
                    );

                } catch (IOException error) {

                    showSendError(
                            token,
                            error.getMessage(),
                            createStarted,
                            documents.size()
                    );

                } catch (JSONException error) {

                    showSendError(
                            token,
                            "Respuesta incorrecta del servidor.",
                            true,
                            documents.size()
                    );
                }
            }
        });
    }

    private void showSendSuccess(final String token) {

        runOnUiThread(new Runnable() {

            @Override
            public void run() {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (!token.equals(
                        SessionManager.getInstance().getToken()
                )) {
                    return;
                }

                sending = false;
                lockCreatedForm();

                new AlertDialog.Builder(
                        VehicleRequestActivity.this
                )
                        .setTitle(R.string.official_success_title)
                        .setMessage(
                                getString(
                                        R.string.official_success,
                                        createdVin,
                                        reviewStatus,
                                        uploadedCount
                                )
                        )
                        .setPositiveButton(
                                android.R.string.ok,
                                null
                        )
                        .show();
            }
        });
    }

    private void showSendError(
            final String token,
            final String detail,
            final boolean uncertain,
            final int totalDocuments
    ) {

        runOnUiThread(new Runnable() {

            @Override
            public void run() {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (!token.equals(
                        SessionManager.getInstance().getToken()
                )) {
                    return;
                }

                sending = false;
                reviewButton.setText(R.string.request_review_button);

                String message;

                if (createdVin != null) {

                    // El vehículo ya existe. No repetimos el POST.
                    lockCreatedForm();

                    message = getString(
                            R.string.official_partial,
                            createdVin,
                            uploadedCount,
                            totalDocuments
                    );

                } else if (uncertain) {

                    // No sabemos si el servidor llegó a crearlo.
                    uncertainCreation = true;
                    reviewButton.setEnabled(false);

                    message = getString(R.string.official_uncertain);

                } else {

                    // El servidor rechazó la operación.
                    reviewButton.setEnabled(true);
                    attachButton.setEnabled(true);
                    removeDocumentsButton.setEnabled(true);

                    message = getString(
                            R.string.official_retry_allowed
                    );
                }

                new AlertDialog.Builder(
                        VehicleRequestActivity.this
                )
                        .setTitle(R.string.official_error_title)
                        .setMessage(detail + "\n\n" + message)
                        .setPositiveButton(
                                android.R.string.ok,
                                null
                        )
                        .show();
            }
        });
    }

    private void lockCreatedForm() {

        plateInput.setEnabled(false);
        vinInput.setEnabled(false);
        brandInput.setEnabled(false);
        modelInput.setEnabled(false);
        yearInput.setEnabled(false);
        mileageInput.setEnabled(false);

        reviewButton.setEnabled(false);
        attachButton.setEnabled(false);
        removeDocumentsButton.setEnabled(false);
    }

    @Override
    protected void onDestroy() {

        executor.shutdownNow();

        super.onDestroy();
    }

}
