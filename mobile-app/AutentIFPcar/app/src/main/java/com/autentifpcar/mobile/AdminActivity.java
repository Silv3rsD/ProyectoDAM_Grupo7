package com.autentifpcar.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.autentifpcar.mobile.api.AdminApi;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AdminActivity extends Activity {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private AdminApi api;

    private Button usersTab;
    private Button changesTab;
    private TextView status;
    private LinearLayout items;

    private boolean usersSection = true;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        // Solo una sesión ADMIN puede abrir la pantalla.
        if (!isAdmin()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_admin);

        api = new AdminApi(
                getString(R.string.api_base_url)
        );

        usersTab = findViewById(R.id.admin_users_tab);
        changesTab = findViewById(R.id.admin_changes_tab);
        status = findViewById(R.id.admin_status);
        items = findViewById(R.id.admin_items);

        usersTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                usersSection = true;
                updateTabs();
                loadPending();
            }
        });

        changesTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                usersSection = false;
                updateTabs();
                loadPending();
            }
        });

        updateTabs();
        loadPending();
    }

    private boolean isAdmin() {
        SessionManager session = SessionManager.getInstance();

        return session.isLoggedIn()
                && "ADMIN".equals(session.getRole());
    }

    private boolean validSession(String token) {
        return !isFinishing()
                && !isDestroyed()
                && isAdmin()
                && token.equals(
                SessionManager.getInstance().getToken()
        );
    }

    private void updateTabs() {
        usersTab.setAlpha(usersSection ? 1f : 0.6f);
        changesTab.setAlpha(usersSection ? 0.6f : 1f);
    }

    // Carga las solicitudes de la sección seleccionada.
    private void loadPending() {

        if (!isAdmin()) {
            finish();
            return;
        }

        final String token =
                SessionManager.getInstance().getToken();

        final boolean users = usersSection;

        status.setText("Cargando solicitudes...");
        items.removeAllViews();

        executor.execute(new Runnable() {

            @Override
            public void run() {

                try {

                    final JSONArray first = users
                            ? api.getTechnicians(token)
                            : api.getVehicles(token);

                    final JSONArray second = users
                            ? new JSONArray()
                            : api.getRecords(token);

                    runOnUiThread(new Runnable() {

                        @Override
                        public void run() {

                            if (!validSession(token)
                                    || users != usersSection) {
                                return;
                            }

                            renderLists(users, first, second);
                        }
                    });

                } catch (IOException | JSONException error) {
                    showError(token, error.getMessage());
                }
            }
        });
    }

    private void renderLists(
            boolean users,
            JSONArray first,
            JSONArray second
    ) {

        items.removeAllViews();

        if (users) {

            addSection(
                    "Solicitudes de técnicos",
                    first,
                    "technician"
            );

            status.setText(
                    "Solicitudes pendientes: " + first.length()
            );

        } else {

            addSection(
                    "Vehículos pendientes",
                    first,
                    "vehicle"
            );

            addSection(
                    "Historiales pendientes",
                    second,
                    "record"
            );

            status.setText(
                    "Solicitudes pendientes: "
                            + (first.length() + second.length())
            );
        }
    }

    private void addSection(
            String title,
            JSONArray data,
            String kind
    ) {

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(20);
        heading.setTextColor(getColor(R.color.text_primary));
        heading.setPadding(0, 20, 0, 12);

        items.addView(heading);

        if (data.length() == 0) {

            TextView empty = new TextView(this);
            empty.setText("No hay solicitudes pendientes.");
            items.addView(empty);
            return;
        }

        for (int i = 0; i < data.length(); i++) {

            JSONObject item = data.optJSONObject(i);

            if (item != null) {
                addItem(item, kind);
            }
        }
    }

    private void addItem(
            final JSONObject item,
            final String kind
    ) {

        String label;

        if ("technician".equals(kind)) {

            label = item.optString("username")
                    + "\n"
                    + item.optString("email");

        } else if ("vehicle".equals(kind)) {

            label = item.optString("licensePlate")
                    + "\n"
                    + item.optString("brand")
                    + " "
                    + item.optString("model");

        } else {

            label = item.optString("type")
                    + " · "
                    + item.optString("vin");
        }

        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);

        button.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View view) {
                loadDetail(kind, item);
            }
        });

        items.addView(button);
    }

    // Construye la ruta al detalle oficial.
    private String pathFor(
            String kind,
            JSONObject item
    ) {

        if ("technician".equals(kind)) {

            return "/api/admin/technicians/"
                    + item.optLong("userId");
        }

        if ("vehicle".equals(kind)) {

            return "/api/admin/vehicles/"
                    + item.optString("vin");
        }

        return "/api/admin/records/"
                + item.optString("type")
                .toLowerCase(Locale.ROOT)
                + "/"
                + item.optInt("id");
    }

    private void loadDetail(
            final String kind,
            final JSONObject item
    ) {

        final String token =
                SessionManager.getInstance().getToken();

        status.setText("Consultando detalle...");

        executor.execute(new Runnable() {

            @Override
            public void run() {

                try {

                    final JSONObject detail = api.getDetail(
                            pathFor(kind, item),
                            token
                    );

                    runOnUiThread(new Runnable() {

                        @Override
                        public void run() {

                            if (!validSession(token)) {
                                return;
                            }

                            status.setText("Detalle obtenido.");
                            showDetail(kind, detail);
                        }
                    });

                } catch (IOException | JSONException error) {
                    showError(token, error.getMessage());
                }
            }
        });
    }

    private void showDetail(
            final String kind,
            final JSONObject detail
    ) {

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(24, 16, 24, 16);

        TextView information = new TextView(this);
        information.setText(buildDetailText(kind, detail));
        information.setTextSize(16);

        content.addView(information);

        // Botones para abrir la documentación privada.
        JSONArray documents = detail.optJSONArray("documents");

        if (documents != null) {

            for (int i = 0; i < documents.length(); i++) {

                final JSONObject document =
                        documents.optJSONObject(i);

                if (document == null) {
                    continue;
                }

                Button open = new Button(this);

                open.setText(
                        "Ver: "
                                + document.optString(
                                "originalFilename"
                        )
                );

                open.setAllCaps(false);

                open.setOnClickListener(
                        new View.OnClickListener() {

                            @Override
                            public void onClick(View view) {
                                openDocument(document);
                            }
                        }
                );

                content.addView(open);
            }
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);

        new AlertDialog.Builder(this)
                .setTitle("Detalle de solicitud")
                .setView(scroll)
                .setNegativeButton("Cerrar", null)
                .setNeutralButton(
                        "Rechazar",
                        new DialogInterface.OnClickListener() {

                            @Override
                            public void onClick(
                                    DialogInterface dialog,
                                    int which
                            ) {
                                askDecision(kind, detail, false);
                            }
                        }
                )
                .setPositiveButton(
                        "Aprobar",
                        new DialogInterface.OnClickListener() {

                            @Override
                            public void onClick(
                                    DialogInterface dialog,
                                    int which
                            ) {
                                askDecision(kind, detail, true);
                            }
                        }
                )
                .show();
    }

    private String buildDetailText(
            String kind,
            JSONObject data
    ) {

        StringBuilder text = new StringBuilder();

        if ("technician".equals(kind)) {

            text.append("Usuario: ")
                    .append(data.optString("username"))
                    .append("\nCorreo: ")
                    .append(data.optString("email"))
                    .append("\nTaller: ")
                    .append(data.optString("workshopName"))
                    .append("\nAcreditación: ")
                    .append(data.optString("accreditationNumber"));

        } else if ("vehicle".equals(kind)) {

            text.append("Matrícula: ")
                    .append(data.optString("licensePlate"))
                    .append("\nVIN: ")
                    .append(data.optString("vin"))
                    .append("\nMarca: ")
                    .append(data.optString("brand"))
                    .append("\nModelo: ")
                    .append(data.optString("model"))
                    .append("\nAño: ")
                    .append(data.optInt("manufacturingYear"))
                    .append("\nKilometraje: ")
                    .append(data.optInt("currentMileage"))
                    .append("\nSolicitante: ")
                    .append(data.optString("createdBy"));

        } else {

            text.append("Tipo: ")
                    .append(data.optString("type"))
                    .append("\nVIN: ")
                    .append(data.optString("vin"))
                    .append("\nSolicitante: ")
                    .append(data.optString("submittedBy"))
                    .append("\n\nDatos:\n")
                    .append(data.optJSONObject("data"));
        }

        JSONArray documents = data.optJSONArray("documents");

        text.append("\n\nDocumentos: ")
                .append(documents == null ? 0 : documents.length());

        return text.toString();
    }

    // Confirmación para aprobar o solicitar motivo de rechazo.
    private void askDecision(
            final String kind,
            final JSONObject detail,
            boolean approve
    ) {

        if (approve) {

            new AlertDialog.Builder(this)
                    .setMessage("¿Aprobar esta solicitud?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton(
                            "Aprobar",
                            new DialogInterface.OnClickListener() {

                                @Override
                                public void onClick(
                                        DialogInterface dialog,
                                        int which
                                ) {
                                    sendDecision(
                                            kind,
                                            detail,
                                            "APPROVED",
                                            null
                                    );
                                }
                            }
                    )
                    .show();

            return;
        }

        final EditText reason = new EditText(this);
        reason.setHint("Motivo del rechazo");
        reason.setMinLines(2);

        final AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle("Rechazar solicitud")
                        .setView(reason)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Rechazar", null)
                        .create();

        dialog.setOnShowListener(
                new DialogInterface.OnShowListener() {

                    @Override
                    public void onShow(DialogInterface ignored) {

                        dialog.getButton(
                                AlertDialog.BUTTON_POSITIVE
                        ).setOnClickListener(
                                new View.OnClickListener() {

                                    @Override
                                    public void onClick(View view) {

                                        String note = reason.getText()
                                                .toString().trim();

                                        if (note.isEmpty()
                                                || note.length() > 2000) {

                                            reason.setError(
                                                    "Indica un motivo "
                                                            + "de hasta 2000 caracteres."
                                            );
                                            return;
                                        }

                                        dialog.dismiss();

                                        sendDecision(
                                                kind,
                                                detail,
                                                "REJECTED",
                                                note
                                        );
                                    }
                                }
                        );
                    }
                }
        );

        dialog.show();
    }

    private void sendDecision(
            final String kind,
            final JSONObject detail,
            final String decision,
            final String note
    ) {

        final String token =
                SessionManager.getInstance().getToken();

        status.setText("Guardando decisión...");

        executor.execute(new Runnable() {

            @Override
            public void run() {

                try {

                    api.review(
                            pathFor(kind, detail),
                            token,
                            decision,
                            note
                    );

                    runOnUiThread(new Runnable() {

                        @Override
                        public void run() {

                            if (!validSession(token)) {
                                return;
                            }

                            Toast.makeText(
                                    AdminActivity.this,
                                    "Decisión guardada.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            loadPending();
                        }
                    });

                } catch (IOException | JSONException error) {
                    showError(token, error.getMessage());
                }
            }
        });
    }

    // Descargamos el documento en caché y lo abrimos.
    private void openDocument(final JSONObject document) {

        final String token =
                SessionManager.getInstance().getToken();

        status.setText("Abriendo documento...");

        executor.execute(new Runnable() {

            @Override
            public void run() {

                try {

                    long id = document.getLong("id");

                    String type = document.optString(
                            "contentType"
                    );

                    String extension;

                    if ("application/pdf".equals(type)) {
                        extension = ".pdf";
                    } else if ("image/jpeg".equals(type)) {
                        extension = ".jpg";
                    } else if ("image/png".equals(type)) {
                        extension = ".png";
                    } else {
                        throw new IOException(
                                "Tipo de documento no admitido."
                        );
                    }

                    byte[] content =
                            api.downloadDocument(id, token);

                    File directory = new File(
                            getCacheDir(),
                            "admin-documents"
                    );

                    if (!directory.exists()
                            && !directory.mkdirs()) {

                        throw new IOException(
                                "No se puede crear la carpeta temporal."
                        );
                    }

                    final File file = new File(
                            directory,
                            "document-" + id + extension
                    );

                    try (FileOutputStream output =
                                 new FileOutputStream(file)) {

                        output.write(content);
                    }

                    final String mimeType = type;

                    runOnUiThread(new Runnable() {

                        @Override
                        public void run() {

                            if (!validSession(token)) {
                                return;
                            }

                            viewDocument(file, mimeType);
                        }
                    });

                } catch (IOException | JSONException error) {
                    showError(token, error.getMessage());
                }
            }
        });
    }

    private void viewDocument(
            File file,
            String mimeType
    ) {

        Uri uri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".adminfiles",
                file
        );

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, mimeType);
        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
        );

        try {

            startActivity(intent);
            status.setText("Documento abierto.");

        } catch (ActivityNotFoundException error) {

            status.setText(
                    "No hay una aplicación para abrir este documento."
            );
        }
    }

    private void showError(
            final String token,
            final String message
    ) {

        runOnUiThread(new Runnable() {

            @Override
            public void run() {

                if (!validSession(token)) {
                    return;
                }

                status.setText(
                        "No se pudo completar la operación: "
                                + message
                );
            }
        });
    }

    @Override
    protected void onDestroy() {

        executor.shutdownNow();

        super.onDestroy();
    }
}
