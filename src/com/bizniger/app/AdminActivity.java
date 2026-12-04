package com.bizniger.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminActivity extends Activity {

    private DatabaseHelper db;
    private TextView tvStats;
    private ListView listUsers, listCatalog;
    private List<Map<String, String>> usersData = new ArrayList<>();
    private List<Map<String, String>> catalogData = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        attachChangeAdminPinButton();
        attachActivatePremiumButton();
        if (!getIntent().getBooleanExtra("admin_authorized", false)) {
            Toast.makeText(this, "Acces administrateur refuse", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }


        db = new DatabaseHelper(this);
        tvStats = findViewById(R.id.tvAdminStats);
        listUsers = findViewById(R.id.listAdminUsers);
        listCatalog = findViewById(R.id.listAdminCatalog);

        findViewById(R.id.btnAdminClose).setOnClickListener(v -> finish());

        listUsers.setOnItemClickListener((parent, view, position, id) -> {
            Map<String, String> u = usersData.get(position);
            int uid = Integer.parseInt(u.get("id"));
            String st = u.get("status");
            String actionLabel = "ACTIVE".equals(st) ? "Suspendre" : "Activer";

            new AlertDialog.Builder(this)
                    .setTitle(u.get("name"))
                    .setMessage("Tél : " + u.get("phone") + " - " + u.get("city") + " [" + st + "]")
                    .setPositiveButton(actionLabel, (d, w) -> {
                        db.toggleUserStatus(uid, st);
                        refresh();
                    })
                    .setNeutralButton("Supprimer", (d, w) -> {
                        db.deleteUser(uid);
                        Toast.makeText(this, "Utilisateur supprimé", Toast.LENGTH_SHORT).show();
                        refresh();
                    })
                    .setNegativeButton("Fermer", null)
                    .show();
        });

        listCatalog.setOnItemClickListener((parent, view, position, id) -> {
            Map<String, String> item = catalogData.get(position);
            int itemId = Integer.parseInt(item.get("id"));
            String type = item.get("type");

            new AlertDialog.Builder(this)
                    .setTitle("Supprimer cet élément ?")
                    .setMessage(item.get("label"))
                    .setPositiveButton("Supprimer", (d, w) -> {
                        if ("service".equals(type)) db.deleteService(itemId);
                        else db.deleteProduct(itemId);
                        Toast.makeText(this, "Supprimé", Toast.LENGTH_SHORT).show();
                        refresh();
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        });

        refresh();
    }

    private void refresh() {
        usersData = db.getAllUsers();
        catalogData = db.getAllCatalogAdmin();
        tvStats.setText("Membres : " + usersData.size() + " | Prestations : " + db.getServicesCount() + " | Produits : " + db.getProductsCount());

        List<String> uLabels = new ArrayList<>();
        for (Map<String, String> u : usersData) {
            uLabels.add(u.get("name") + " (" + u.get("phone") + ") - " + u.get("city") + " [" + u.get("status") + "]");
        }
        listUsers.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, uLabels));

        List<String> cLabels = new ArrayList<>();
        for (Map<String, String> m : catalogData) cLabels.add(m.get("label"));
        listCatalog.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, cLabels));
    }

    private void attachChangeAdminPinButton() {
        try {
            android.view.View root = findViewById(android.R.id.content);
            android.view.ViewGroup targetGroup = null;
            if (root instanceof android.view.ViewGroup) {
                android.view.ViewGroup vg = (android.view.ViewGroup) root;
                if (vg.getChildCount() > 0 && vg.getChildAt(0) instanceof android.view.ViewGroup) {
                    targetGroup = (android.view.ViewGroup) vg.getChildAt(0);
                } else {
                    targetGroup = vg;
                }
            }
            if (targetGroup == null) return;
            if (targetGroup.findViewWithTag("btn_change_admin_pin") != null) return;

            android.widget.Button btnPin = new android.widget.Button(this);
            btnPin.setTag("btn_change_admin_pin");
            btnPin.setText("Modifier PIN admin");
            btnPin.setAllCaps(false);
            btnPin.setOnClickListener(v -> showChangeAdminPinDialog());

            if (targetGroup instanceof android.widget.LinearLayout) {
                android.widget.LinearLayout ll = (android.widget.LinearLayout) targetGroup;
                android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                );
                int pad = (int) (10 * getResources().getDisplayMetrics().density);
                lp.setMargins(pad, pad, pad, pad);
                ll.addView(btnPin, 0, lp);
            } else {
                targetGroup.addView(btnPin);
            }
        } catch (Exception ignored) {}
    }

    private void showChangeAdminPinDialog() {
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        final android.widget.EditText etNewPin = new android.widget.EditText(this);
        etNewPin.setHint("Nouveau code PIN (4 à 8 chiffres)");
        etNewPin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        box.addView(etNewPin);

        final android.widget.EditText etConfirmPin = new android.widget.EditText(this);
        etConfirmPin.setHint("Confirmer le nouveau code PIN");
        etConfirmPin.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        box.addView(etConfirmPin);

        new android.app.AlertDialog.Builder(this)
                .setTitle("Modifier le code PIN administrateur")
                .setView(box)
                .setPositiveButton("Enregistrer", (d, w) -> {
                    String p1 = etNewPin.getText().toString().trim();
                    String p2 = etConfirmPin.getText().toString().trim();
                    if (!p1.matches("\\d{4,8}")) {
                        android.widget.Toast.makeText(this, "Le PIN doit contenir 4 à 8 chiffres.", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!p1.equals(p2)) {
                        android.widget.Toast.makeText(this, "Les deux codes PIN ne correspondent pas.", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        android.content.SharedPreferences sp = getSharedPreferences(LoginActivity.ADMIN_PREFS_NAME, MODE_PRIVATE);
                        sp.edit().putString(LoginActivity.KEY_ADMIN_PIN, p1).apply();
                        android.widget.Toast.makeText(this, "Code PIN admin mis à jour.", android.widget.Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        android.widget.Toast.makeText(this, "Erreur lors de l enregistrement du PIN.", android.widget.Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void attachActivatePremiumButton() {
        try {
            android.view.View root = findViewById(android.R.id.content);
            android.view.ViewGroup targetGroup = null;
            if (root instanceof android.view.ViewGroup) {
                android.view.ViewGroup vg = (android.view.ViewGroup) root;
                if (vg.getChildCount() > 0 && vg.getChildAt(0) instanceof android.view.ViewGroup) {
                    targetGroup = (android.view.ViewGroup) vg.getChildAt(0);
                } else {
                    targetGroup = vg;
                }
            }
            if (targetGroup == null) return;
            if (targetGroup.findViewWithTag("btn_activate_shop_premium") != null) return;

            android.widget.Button btnPrem = new android.widget.Button(this);
            btnPrem.setTag("btn_activate_shop_premium");
            btnPrem.setText("Activer Premium");
            btnPrem.setAllCaps(false);
            btnPrem.setOnClickListener(v -> showActivatePremiumDialog());

            if (targetGroup instanceof android.widget.LinearLayout) {
                android.widget.LinearLayout ll = (android.widget.LinearLayout) targetGroup;
                android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                );
                int pad = (int) (10 * getResources().getDisplayMetrics().density);
                lp.setMargins(pad, pad, pad, pad);
                int insertIdx = ll.getChildCount() > 0 ? 1 : 0;
                ll.addView(btnPrem, insertIdx, lp);
            } else {
                targetGroup.addView(btnPrem);
            }
        } catch (Exception ignored) {}
    }

    private void showActivatePremiumDialog() {
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        final android.widget.EditText etUserId = new android.widget.EditText(this);
        etUserId.setHint("ID vendeur (ex. 1)");
        etUserId.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        box.addView(etUserId);

        final android.widget.EditText etDays = new android.widget.EditText(this);
        etDays.setHint("Nombre de jours (défaut : 30)");
        etDays.setText("30");
        etDays.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        box.addView(etDays);

        new android.app.AlertDialog.Builder(this)
                .setTitle("Activer / Prolonger Boutique Premium")
                .setView(box)
                .setPositiveButton("Valider", (d, w) -> {
                    String uidStr = etUserId.getText().toString().trim();
                    String daysStr = etDays.getText().toString().trim();
                    if (uidStr.isEmpty()) {
                        android.widget.Toast.makeText(this, "Veuillez saisir l'ID vendeur.", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int uid;
                    int days = 30;
                    try {
                        uid = Integer.parseInt(uidStr);
                        if (uid <= 0) {
                            android.widget.Toast.makeText(this, "L'ID vendeur doit être supérieur à 0.", android.widget.Toast.LENGTH_SHORT).show();
                            return;
                        }
                    } catch (Exception e) {
                        android.widget.Toast.makeText(this, "ID vendeur invalide.", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        if (!daysStr.isEmpty()) days = Integer.parseInt(daysStr);
                    } catch (Exception ignored) {
                        days = 30;
                    }
                    if (days <= 0) days = 30;

                    try {
                        DatabaseHelper dbHelper = new DatabaseHelper(this);
                        boolean ok = dbHelper.activateShopPremiumDays(uid, days);
                        if (ok) {
                            android.widget.Toast.makeText(this, "Premium activé/prolongé de " + days + " j pour ID #" + uid + ".", android.widget.Toast.LENGTH_LONG).show();
                        } else {
                            android.widget.Toast.makeText(this, "Impossible d'activer le Premium pour ID #" + uid + ".", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        android.widget.Toast.makeText(this, "Erreur base de données : " + e.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

}
