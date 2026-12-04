package com.autentifpcar.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Locale;

public class VehicleRequestActivity extends Activity {

    private EditText plateInput;
    private EditText vinInput;
    private EditText brandInput;
    private EditText modelInput;
    private EditText yearInput;
    private EditText mileageInput;
    private EditText notesInput;

    private Button reviewButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
    }

    private void reviewVehicle() {

        // Recogemos los datos del formulario.
        String plate = MainActivity.normalizePlate(
                plateInput.getText().toString()
        );

        String vin = vinInput.getText().toString()
                .trim()
                .toUpperCase(Locale.ROOT);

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

        // Mostramos los datos revisados.
        // Todavía no enviamos ninguna petición a la API.
        new AlertDialog.Builder(this)
                .setTitle(R.string.request_review_title)
                .setMessage(
                        summary + "\n\n"
                                + getString(R.string.request_not_sent)
                )
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}
