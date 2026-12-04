package com.bizniger.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Map;

public class LoginActivity extends Activity {

    private static final String ADMIN_PIN = "8492";

    public static final String ADMIN_PREFS_NAME = "bizniger_admin_prefs";
    public static final String KEY_ADMIN_PIN = "admin_pin";

    public static String getCurrentAdminPin(android.content.Context ctx) {
        try {
            android.content.SharedPreferences sp = ctx.getSharedPreferences(ADMIN_PREFS_NAME, android.content.Context.MODE_PRIVATE);
            String saved = sp.getString(KEY_ADMIN_PIN, ADMIN_PIN);
            return (saved != null && !saved.trim().isEmpty()) ? saved.trim() : ADMIN_PIN;
        } catch (Exception e) {
            return ADMIN_PIN;
        }
    }


    private DatabaseHelper db;
    private EditText etPhone, etPassword;
    private Button btnLogin, btnGoRegister;
    private TextView tvAdminAccess;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db = new DatabaseHelper(this);
        etPhone = findViewById(R.id.etLoginPhone);
        etPassword = findViewById(R.id.etLoginPassword);
        btnLogin = findViewById(R.id.btnLoginSubmit);
        btnGoRegister = findViewById(R.id.btnGoToRegister);
        tvAdminAccess = findViewById(R.id.tvLoginAdminAccess);

        btnLogin.setOnClickListener(v -> {
            String phone = etPhone.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();

            if (phone.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Entrez votre téléphone et votre mot de passe", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, String> user = db.loginUser(phone, pass);
            if (user == null) {
                Toast.makeText(this, "Numéro ou mot de passe incorrect", Toast.LENGTH_SHORT).show();
                return;
            }

            if ("SUSPENDED".equals(user.get("status"))) {
                Toast.makeText(this, "Compte suspendu. Contactez l'administrateur.", Toast.LENGTH_LONG).show();
                return;
            }

            SharedPreferences prefs = getSharedPreferences("bizniger_session", MODE_PRIVATE);
            prefs.edit().putInt("user_id", Integer.parseInt(user.get("id"))).apply();

            Toast.makeText(this, "Bienvenue " + user.get("name"), Toast.LENGTH_SHORT).show();
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
        });

        btnGoRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });

        android.widget.TextView tvForgot = new android.widget.TextView(this);
        tvForgot.setText("Mot de passe oublie ?");
        tvForgot.setPadding(0, 24, 0, 12);
        tvForgot.setTextColor(0xFF0D6E6E);
        if (btnGoRegister.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup parent = (android.view.ViewGroup) btnGoRegister.getParent();
            int pos = parent.indexOfChild(btnGoRegister);
            parent.addView(tvForgot, pos + 1 >= 0 ? pos + 1 : -1);
        }

        tvForgot.setOnClickListener(v -> {
            android.widget.LinearLayout box = new android.widget.LinearLayout(this);
            box.setOrientation(android.widget.LinearLayout.VERTICAL);
            box.setPadding(40, 24, 40, 8);

            final android.widget.EditText etResetPhone = new android.widget.EditText(this);
            etResetPhone.setHint("Telephone du compte (ex: 90123456)");
            etResetPhone.setInputType(InputType.TYPE_CLASS_PHONE);
            String currentTypedPhone = etPhone.getText().toString().trim();
            if (!currentTypedPhone.isEmpty()) etResetPhone.setText(currentTypedPhone);

            final android.widget.EditText etNewPass = new android.widget.EditText(this);
            etNewPass.setHint("Nouveau mot de passe (min. 4 car.)");
            etNewPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

            box.addView(etResetPhone);
            box.addView(etNewPass);

            new AlertDialog.Builder(this)
                    .setTitle("Reinitialiser le mot de passe")
                    .setView(box)
                    .setPositiveButton("Valider", (d, w) -> {
                        String pVal = etResetPhone.getText().toString().trim();
                        String npVal = etNewPass.getText().toString().trim();
                        if (pVal.isEmpty() || npVal.length() < 4) {
                            Toast.makeText(this, "Numero requis et mot de passe (4 car. min.)", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        boolean ok = db.resetPasswordByPhone(pVal, npVal);
                        if (ok) {
                            etPhone.setText(pVal);
                            etPassword.setText("");
                            Toast.makeText(this, "Mot de passe mis a jour. Connectez-vous.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Aucun compte trouve avec ce numero", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        });


        tvAdminAccess.setOnClickListener(v -> {
            final EditText pinInput = new EditText(this);
            pinInput.setHint("Saisir le code PIN admin");
            pinInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);

            new AlertDialog.Builder(this)
                    .setTitle("Panel Administrateur")
                    .setView(pinInput)
                    .setPositiveButton("Entrer", (d, w) -> {
                        if (getCurrentAdminPin(this).equals(pinInput.getText().toString().trim())) {
                            Intent adm = new Intent(LoginActivity.this, AdminActivity.class);
                            adm.putExtra("admin_authorized", true);
                            startActivity(adm);
                        } else {
                            Toast.makeText(this, "Code PIN invalide", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        });
    }
}
