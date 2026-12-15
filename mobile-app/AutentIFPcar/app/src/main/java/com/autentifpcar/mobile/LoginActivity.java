package com.autentifpcar.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.autentifpcar.mobile.api.AuthApi;

import org.json.JSONException;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends Activity {

    private EditText usernameInput;
    private EditText passwordInput;
    private Button loginButton;
    private TextView loginStatus;

    private AuthApi authApi;

    // Ejecutamos las peticiones fuera del hilo principal.
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Token temporal de esta pantalla.
    //private String sessionToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login);

        usernameInput = findViewById(R.id.login_username);
        passwordInput = findViewById(R.id.login_password);
        loginButton = findViewById(R.id.login_button);
        loginStatus = findViewById(R.id.login_status);

        authApi = new AuthApi(getString(R.string.api_base_url));

        loginButton.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {
                login();
            }
        });
    }

    private void login() {

        final String username = usernameInput.getText().toString().trim();

        final String password = passwordInput.getText().toString();

        usernameInput.setError(null);
        passwordInput.setError(null);

        if (username.isEmpty()) {
            usernameInput.setError(
                    getString(R.string.login_username_required)
            );
            usernameInput.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            passwordInput.setError(getString(R.string.login_password_required));
            passwordInput.requestFocus();
            return;
        }

        // Indicamos que estamos realizando la petición.
        loginButton.setEnabled(false);
        loginStatus.setText(R.string.login_loading);
        loginStatus.setVisibility(View.VISIBLE);

        // Comunicación con el servidor en segundo plano.
        executor.execute(new Runnable() {

            @Override
            public void run() {

                try {
                    final AuthApi.LoginResult result = authApi.login(username, password);

                    runOnUiThread(new Runnable() {

                        @Override
                        public void run() {

                            if (isFinishing() || isDestroyed()) {
                                return;
                            }

                            /*
                            // Conservamos temporalmente el JWT en memoria.
                            sessionToken = result.getToken();

                            loginButton.setEnabled(true);
                            passwordInput.setText("");

                            loginStatus.setText(getString( R.string.login_success, result.getRole()
                                    ));
                             */

                            // Guardamos el token y el rol en SessionManager.
                            SessionManager.getInstance().saveSession(
                                    result.getToken(),
                                    result.getRole()
                            );

                            // Limpiamos la contraseña de la pantalla.
                            passwordInput.setText("");

                            // Cerramos LoginActivity para regresar a MainActivity.
                            finish();
                        }
                    });

                } catch (AuthApi.HttpException error) {

                    int code = error.getStatusCode();

                    if (code == 401) {
                        showMessage(R.string.login_invalid_credentials);

                    } else if (code == 403) {
                        showMessage(R.string.login_access_denied);

                    } else if (code == 400) {
                        showMessage(R.string.login_bad_request);

                    } else {
                        showMessage(R.string.login_server_error);
                    }

                } catch (JSONException error) {
                    showMessage(R.string.login_invalid_response);

                } catch (IOException error) {
                    showMessage(R.string.login_connection_error);
                }
            }
        });
    }

    private void showMessage(final int messageId) {

        runOnUiThread(new Runnable() {

            @Override
            public void run() {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                loginButton.setEnabled(true);
                loginStatus.setText(messageId);
                loginStatus.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    protected void onDestroy() {

        //sessionToken = null;
        executor.shutdownNow();

        super.onDestroy();
    }
}
