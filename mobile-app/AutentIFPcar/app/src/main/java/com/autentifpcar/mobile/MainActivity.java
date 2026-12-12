package com.autentifpcar.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.json.JSONException;

import java.io.IOException;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.content.Intent;

import com.autentifpcar.mobile.api.AuthApi;
import com.autentifpcar.mobile.api.VehicleApi;

public class MainActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText plateInput;
    private Button searchButton;
    private ProgressBar loading;
    private TextView status;
    private TextView vehicleData;
    private LinearLayout vehicleDetails;
    private LinearLayout historySection;
    private LinearLayout historyList;
    private TextView historyStatus;
    private VehicleApi vehicleApi;
    private Button openLoginButton;
    private TextView sessionStatus;
    private AuthApi authApi;
    private Button requestVehicleButton;
    private Button adminButton;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);

        vehicleApi = new VehicleApi(getString(R.string.api_base_url));
        authApi = new AuthApi(getString(R.string.api_base_url));

        plateInput = findViewById(R.id.plate_input);
        searchButton = findViewById(R.id.search_button);
        loading = findViewById(R.id.loading);
        status = findViewById(R.id.status);
        vehicleData = findViewById(R.id.vehicle_data);
        vehicleDetails = findViewById(R.id.vehicle_details);
        historySection = findViewById(R.id.history_section);
        historyList = findViewById(R.id.history_list);
        historyStatus = findViewById(R.id.history_status);
        searchButton.setOnClickListener(view -> search());

        openLoginButton = findViewById(R.id.open_login_button);
        sessionStatus = findViewById(R.id.session_status);

        openLoginButton.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {

                SessionManager session = SessionManager.getInstance();

                if (session.isLoggedIn()) {

                    // Cerramos sesión.
                    session.logout();

                    requestVehicleButton.setVisibility(View.GONE);
                    adminButton.setVisibility(View.GONE);

                    openLoginButton.setText(R.string.login_button_text);
                    sessionStatus.setText(R.string.session_logged_out);

                } else {

                    // Abrimos el login.
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);

                    startActivity(intent);
                }
            }
        });

        requestVehicleButton = findViewById(R.id.request_vehicle_button);

        requestVehicleButton.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {

                if (!SessionManager.getInstance().isLoggedIn()) {
                    return;
                }

                Intent intent = new Intent(
                        MainActivity.this,
                        VehicleRequestActivity.class
                );

                startActivity(intent);
            }
        });

        adminButton = findViewById(R.id.admin_button);

        adminButton.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {

                SessionManager session =
                        SessionManager.getInstance();

                if (!session.isLoggedIn()
                        || !"ADMIN".equals(session.getRole())) {
                    return;
                }

                Intent intent = new Intent(
                        MainActivity.this,
                        AdminActivity.class
                );

                startActivity(intent);
            }
        });
    }


    @Override
    protected void onResume() {
        super.onResume();

        // Actualizamos la sesión al volver a esta pantalla.
        refreshSession();
    }

    private void refreshSession() {

        final String token = SessionManager.getInstance().getToken();

        adminButton.setVisibility(View.GONE);

        //requestVehicleButton.setVisibility(View.GONE);

        // Si no hay JWT, mostramos la opción de iniciar sesión.
        if (token == null || token.isEmpty()) {

            openLoginButton.setText(R.string.login_button_text);
            sessionStatus.setText(R.string.session_not_logged_in);

            return;
        }

        // Hay un token: comprobamos si sigue siendo válido.
        openLoginButton.setText(R.string.session_logout);
        sessionStatus.setText(R.string.session_checking);

        executor.execute(new Runnable() {

            @Override
            public void run() {

                try {

                    final String username = authApi.getCurrentUsername(token);

                    //requestVehicleButton.setVisibility(View.VISIBLE);

                    runOnUiThread(new Runnable() {

                        @Override
                        public void run() {

                            if (isFinishing() || isDestroyed()) {
                                return;
                            }

                            // Comprobamos que seguimos usando la misma sesión.
                            if (!token.equals(
                                    SessionManager.getInstance().getToken()
                            )) {
                                return;
                            }

                            // Ahora sí: estamos en el hilo principal.
                            requestVehicleButton.setVisibility(View.VISIBLE);

                            String role = SessionManager.getInstance().getRole();

                            adminButton.setVisibility( "ADMIN".equals(role) ? View.VISIBLE : View.GONE);

                            sessionStatus.setText( getString(
                                            R.string.session_active,
                                            username,
                                            role
                                    ));
                        }
                    });

                } catch (AuthApi.HttpException error) {

                    if (error.getStatusCode() == 401) {

                        // El servidor ha rechazado el JWT.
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

                                SessionManager.getInstance().logout();

                                openLoginButton.setText(
                                        R.string.login_button_text
                                );

                                sessionStatus.setText(
                                        R.string.session_expired
                                );
                            }
                        });

                    } else {

                        showSessionWarning(token);
                    }

                } catch (IOException error) {

                    showSessionWarning(token);

                } catch (JSONException error) {

                    showSessionWarning(token);
                }
            }
        });
    }

    private void showSessionWarning(final String token) {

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

                sessionStatus.setText(R.string.session_check_failed);
            }
        });
    }

    private void search() {
        String plate = normalizePlate(plateInput.getText().toString());

        // Ocultamos los resultados anteriores
        vehicleDetails.setVisibility(View.GONE);
        historySection.setVisibility(View.GONE);
        historyList.removeAllViews();

        // Comprobamos que sea válida
        if (!isValidPlate(plate)) {
            plateInput.setError(getString(R.string.invalid_plate));
            status.setText(R.string.invalid_plate);
            return;
        }

        // Quitamos cualquier error anterior
        plateInput.setError(null);

        // Mostramos que estamos buscando
        setLoading(true);

        // Realizamos la consulta en segundo plano
        executor.execute(() -> fetchVehicle(plate));
    }


    static String normalizePlate(String plate) {

        return plate.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    static boolean isValidPlate(String plate) {

        return plate.matches("[A-Z0-9-]{4,15}");
    }



    private void fetchVehicle(String plate) {

        try {
            // Consultamos el vehículo
            Vehicle vehicle = vehicleApi.findByPlate(plate);

            // Volvemos al hilo de la interfaz
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                setLoading(false);
                showVehicle(vehicle);
            });

        } catch (VehicleApi.HttpException error) {

            int code = error.getStatusCode();

            if (code == 400) {
                showMessage(R.string.bad_request);
            } else if (code == 404) {
                showMessage(R.string.not_found);
            } else {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    setLoading(false);
                    status.setText(
                            getString(R.string.server_error, code)
                    );
                });
            }
        } catch (JSONException error) {
            showMessage(R.string.invalid_response);
        } catch (IOException error) {
            showMessage(R.string.connection_error);
        }
    }

    private void showVehicle(Vehicle vehicle) {

        String mileage = NumberFormat.getIntegerInstance(new Locale("es", "ES")).format(vehicle.getCurrentMileage());

        String details = getString(R.string.plate_label,
                        vehicle.getLicensePlate()) + "\n"

                        + getString(R.string.model_label,
                        vehicle.getBrand(),
                        vehicle.getModel()) + "\n"

                        + getString(R.string.year_label,
                        vehicle.getManufacturingYear()) + "\n"

                        + getString(R.string.mileage_label,
                        mileage) + "\n"

                        + getString(R.string.vin_label,
                        vehicle.getVin());

        vehicleData.setText(details);
        vehicleDetails.setVisibility(View.VISIBLE);
        status.setText("");

        // Mostramos datos de ejemplo solo para nuestro vehículo simulado.
        if ("1234ABC".equals(vehicle.getLicensePlate())
                && "WVWZZZ1JZXW000001".equals(vehicle.getVin())) {

            showDemoHistory();

        } else {

            // El historial real todavía no está conectado.
            historyStatus.setText(R.string.history_pending);
            historySection.setVisibility(View.VISIBLE);
        }
    }


    private void showMessage(int messageId) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            status.setText(messageId);
        });
    }

    private void showDemoHistory() {
        // El historial real todavía no está conectado a la API.
        historyList.removeAllViews();
        historyStatus.setText(R.string.history_pending);
        historySection.setVisibility(View.VISIBLE);
    }

    /*
    private void showDemoHistory() {


        // Registros ficticios para probar la interfaz.
        HistoryRecord[] records = {
                new HistoryRecord(
                        "ITV",
                        "2026-03-18",
                        "Inspección favorable"
                ),
                new HistoryRecord(
                        "Reparación",
                        "2026-02-03",
                        "Sustitución de embrague"
                )
        };

        // Eliminamos cualquier registro anterior.
        historyList.removeAllViews();

        // Espacio vertical expresado en dp.
        int space = Math.round(
                12 * getResources().getDisplayMetrics().density
        );

        // Recorremos los registros.
        for (HistoryRecord record : records) {

            TextView item = new TextView(this);

            item.setText(record.getType() + " · " + record.getDate() + "\n" + record.getDescription());

            item.setTextColor(getColor(R.color.text_primary));
            item.setTextSize(16);
            item.setPadding(0, space, 0, space);

            // Añadimos el registro a la lista visual.
            historyList.addView(item);
        }

        // Dejamos claro que los datos son ficticios.
        historyStatus.setText(R.string.history_demo_warning);

        // Mostramos la tarjeta.
        historySection.setVisibility(View.VISIBLE);
    }

     */


    private void setLoading(boolean value) {
        searchButton.setEnabled(!value);
        loading.setVisibility(value ? View.VISIBLE : View.GONE);
        if (value) status.setText(R.string.loading);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
