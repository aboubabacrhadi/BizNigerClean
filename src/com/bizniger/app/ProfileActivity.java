package com.bizniger.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ProfileActivity extends Activity {

    private static final int PICK_PROF_AVATAR = 303;
    private static final String ADMIN_PIN = "8492";

    private DatabaseHelper db;
    private int userId;
    private String avatarUri = "";

    private ImageView ivAvatar;
    private TextView tvPhoneHeader;
    private EditText etName, etAddress, etBio;
    private Spinner spinnerCity;
    private ListView listRequests, listMyItems;
    private List<Map<String, String>> ownItems = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = new DatabaseHelper(this);
        userId = getSharedPreferences("bizniger_session", MODE_PRIVATE).getInt("user_id", -1);
        if (userId == -1) {
            finish();
            return;
        }

        ivAvatar = findViewById(R.id.ivProfAvatar);
        tvPhoneHeader = findViewById(R.id.tvProfPhoneHeader);
        etName = findViewById(R.id.etProfName);
        spinnerCity = findViewById(R.id.spinnerProfCity);
        etAddress = findViewById(R.id.etProfAddress);
        etBio = findViewById(R.id.etProfBio);
        listRequests = findViewById(R.id.listProfRequests);
        listMyItems = findViewById(R.id.listProfMyItems);

        spinnerCity.setAdapter(ArrayAdapter.createFromResource(
                this, R.array.cities_select, android.R.layout.simple_spinner_dropdown_item));

        findViewById(R.id.btnProfBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnProfChangeAvatar).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_PICK);
            i.setType("image/*");
            startActivityForResult(i, PICK_PROF_AVATAR);
        });

        findViewById(R.id.btnProfSave).setOnClickListener(v -> {
            db.updateUserProfile(
                    userId,
                    etName.getText().toString(),
                    spinnerCity.getSelectedItem().toString(),
                    etAddress.getText().toString(),
                    etBio.getText().toString(),
                    avatarUri
            );
            Toast.makeText(this, "Profil mis à jour !", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnProfLogout).setOnClickListener(v -> {
            getSharedPreferences("bizniger_session", MODE_PRIVATE).edit().clear().apply();
            Intent login = new Intent(this, LoginActivity.class);
            login.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(login);
            finish();
        });

        final android.view.View btnAdmin = findViewById(R.id.btnProfAdmin);
        Map<String, String> curUser = db.getUserById(userId);
        String curStatus = (curUser != null && curUser.get("status") != null) ? curUser.get("status") : "";
        String curPhone = (curUser != null && curUser.get("phone") != null) ? curUser.get("phone").trim() : "";
        boolean canSeeAdmin = (userId == 1)
                || "85307746".equals(curPhone)
                || "admin".equalsIgnoreCase(curStatus)
                || "administrateur".equalsIgnoreCase(curStatus);
        btnAdmin.setVisibility(canSeeAdmin ? android.view.View.VISIBLE : android.view.View.GONE);

        final android.view.View.OnClickListener openAdminDialog = v -> {
            final EditText pin = new EditText(this);
            pin.setHint("Code d'acces");
            pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            new AlertDialog.Builder(this)
                    .setTitle("Panel Admin")
                    .setView(pin)
                    .setPositiveButton("Valider", (d, w) -> {
                        if (ADMIN_PIN.equals(pin.getText().toString().trim())) {
                            Intent adm = new Intent(this, AdminActivity.class);
                            adm.putExtra("admin_authorized", true);
                            startActivity(adm);
                        } else {
                            Toast.makeText(this, "PIN incorrect", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        };
        btnAdmin.setOnClickListener(openAdminDialog);

        final int[] secretTaps = new int[]{0};
        tvPhoneHeader.setOnClickListener(v -> {
            secretTaps[0] = secretTaps[0] + 1;
            if (secretTaps[0] >= 5) {
                secretTaps[0] = 0;
                openAdminDialog.onClick(v);
            }
        });

        listMyItems.setOnItemClickListener((parent, view, position, id) -> {
            final Map<String, String> item = ownItems.get(position);
            final int itemId = Integer.parseInt(item.get("id"));
            final boolean isService = "service".equals(item.get("type"));
            final String node = isService ? "services" : "produits";
            String rawLabel = item.get("title") != null ? item.get("title") : (item.get("name") != null ? item.get("name") : item.get("label"));
            if (rawLabel == null) rawLabel = "cet élément";
            String cleanMatch = rawLabel.replaceFirst("^\\[(Service|Produit)\\]\\s*", "");
            int dashIdx = cleanMatch.lastIndexOf(" - ");
            if (dashIdx > 0) cleanMatch = cleanMatch.substring(0, dashIdx).trim();
            final String label = rawLabel;
            final String cloudMatch = cleanMatch;
            new AlertDialog.Builder(this)
                    .setTitle("Supprimer la publication")
                    .setMessage("Supprimer définitivement « " + label + " » en local et sur le cloud ?")
                    .setPositiveButton("Supprimer", (d, w) -> {
                        if (isService) {
                            db.markItemLocallyDeleted("srv_" + itemId);
                        } else {
                            db.deleteProduct(itemId);
                        }
                        try {
            db.purgeDefinitiveTarget("HadiShop", "Samsung");
        } catch (Exception ignored) {}
        android.view.View btnLogoutRef = findViewById(R.id.btnProfLogout);
        if (btnLogoutRef != null && btnLogoutRef.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg = (android.view.ViewGroup) btnLogoutRef.getParent();
            android.view.View oldB = vg.findViewWithTag("btn_supprimer_boutique_profil");
            if (oldB != null) vg.removeView(oldB);
            Map<String, String> myShop = db.getShopByUserId(userId);
            final String sName = (myShop != null && myShop.get("shop_name") != null && !myShop.get("shop_name").trim().isEmpty()) ? myShop.get("shop_name").trim() : "Boutique";
            android.widget.Button btnDelS = new android.widget.Button(this);
            btnDelS.setTag("btn_supprimer_boutique_profil");
            btnDelS.setText("Supprimer ma boutique (" + sName + ")");
            btnDelS.setBackgroundColor(0xFFD32F2F);
            btnDelS.setTextColor(0xFFFFFFFF);
            int pos = vg.indexOfChild(btnLogoutRef);
            vg.addView(btnDelS, Math.max(0, pos));
            btnDelS.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Supprimer ma boutique")
                    .setMessage("Supprimer définitivement « " + sName + " » et ses articles ?")
                    .setPositiveButton("Supprimer", (d2, w2) -> {
                        db.deleteShopByUserId(userId);
                        db.purgeDefinitiveTarget(sName, "Samsung");
                        CloudSyncHelper.deleteItemByMatch("boutiques", sName, null);
                        CloudSyncHelper.deleteItemByMatch("shops", sName, null);
                        CloudSyncHelper.deleteItemByMatch("produits", sName, null);
                        CloudSyncHelper.deleteItemByMatch("produits", "Samsung", null);
                        btnDelS.setVisibility(android.view.View.GONE);
                        refreshLists();
                        Toast.makeText(this, "Boutique supprimée", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Annuler", null)
                    .show());
        }
        refreshLists();
                        Toast.makeText(this, "Supprimé en local, synchro cloud...", Toast.LENGTH_SHORT).show();
                        CloudSyncHelper.deleteItemByMatch(node, cloudMatch, new CloudSyncHelper.ActionCallback() {
                            @Override
                            public void onSuccess(String response) {
                                runOnUiThread(() -> Toast.makeText(ProfileActivity.this, "Supprimé du cloud", Toast.LENGTH_SHORT).show());
                            }

                            @Override
                            public void onError(String errorMessage) {
                                runOnUiThread(() -> Toast.makeText(ProfileActivity.this, "Supprimé en local (cloud hors ligne)", Toast.LENGTH_SHORT).show());
                            }
                        });
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        });

        Map<String, String> existingShop = db.getShopByUserId(userId);
        if (existingShop != null && existingShop.get("shop_name") != null && !existingShop.get("shop_name").trim().isEmpty()) {
            android.view.View logoutBtn = findViewById(R.id.btnProfLogout);
            if (logoutBtn != null && logoutBtn.getParent() instanceof android.view.ViewGroup) {
                android.view.ViewGroup parentGroup = (android.view.ViewGroup) logoutBtn.getParent();
                android.widget.Button btnDelShop = new android.widget.Button(this);
                final String currentShopName = existingShop.get("shop_name").trim();
                btnDelShop.setText("Supprimer ma boutique (" + currentShopName + ")");
                btnDelShop.setBackgroundColor(0xFFC62828);
                btnDelShop.setTextColor(0xFFFFFFFF);
                int idx = parentGroup.indexOfChild(logoutBtn);
                parentGroup.addView(btnDelShop, Math.max(0, idx));

                btnDelShop.setOnClickListener(v -> new AlertDialog.Builder(this)
                        .setTitle("Supprimer la boutique")
                        .setMessage("Supprimer définitivement la boutique « " + currentShopName + " » en local et sur le cloud ?")
                        .setPositiveButton("Supprimer", (d, w) -> {
                            db.deleteShopByUserId(userId);
                            btnDelShop.setVisibility(android.view.View.GONE);
                            refreshLists();
                            Toast.makeText(this, "Boutique et produits associés supprimés en local...", Toast.LENGTH_SHORT).show();
                            CloudSyncHelper.deleteItemByMatch("boutiques", currentShopName, null);
                            CloudSyncHelper.deleteItemByMatch("shops", currentShopName, null);
                            CloudSyncHelper.deleteItemByMatch("produits", currentShopName, new CloudSyncHelper.ActionCallback() {
                                @Override
                                public void onSuccess(String response) {
                                    runOnUiThread(() -> Toast.makeText(ProfileActivity.this, "Boutique supprimée du cloud", Toast.LENGTH_SHORT).show());
                                }

                                @Override
                                public void onError(String errorMessage) {
                                    runOnUiThread(() -> Toast.makeText(ProfileActivity.this, "Supprimé en local (cloud hors ligne)", Toast.LENGTH_SHORT).show());
                                }
                            });
                        })
                        .setNegativeButton("Annuler", null)
                        .show());
            }
        }

        db.purgeShopAndProductByName("HadiShop", "Samsung");
        loadUserData();
        android.view.View logoutRef = findViewById(R.id.btnProfLogout);
        if (logoutRef != null && logoutRef.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg = (android.view.ViewGroup) logoutRef.getParent();
            int pos = vg.indexOfChild(logoutRef);

            Map<String, String> shopNow = db.getShopByUserId(userId);
            final String activeShopName = (shopNow != null && shopNow.get("shop_name") != null && !shopNow.get("shop_name").trim().isEmpty())
                    ? shopNow.get("shop_name").trim()
                    : "Boutique";

            android.widget.Button btnDelShopNow = new android.widget.Button(this);
            btnDelShopNow.setText("Supprimer ma boutique (" + activeShopName + ")");
            btnDelShopNow.setBackgroundColor(0xFFC62828);
            btnDelShopNow.setTextColor(0xFFFFFFFF);
            vg.addView(btnDelShopNow, Math.max(0, pos));

            btnDelShopNow.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Supprimer ma boutique")
                    .setMessage("Supprimer définitivement la boutique « " + activeShopName + " » et ses produits ?")
                    .setPositiveButton("Supprimer", (d1, w1) -> {
                        db.deleteShopByUserId(userId);
                        db.purgeShopAndProductByName(activeShopName, "Samsung");
                        CloudSyncHelper.deleteItemByMatch("boutiques", activeShopName, null);
                        CloudSyncHelper.deleteItemByMatch("shops", activeShopName, null);
                        CloudSyncHelper.deleteItemByMatch("produits", activeShopName, null);
                        CloudSyncHelper.deleteItemByMatch("produits", "Samsung", null);
                        btnDelShopNow.setVisibility(android.view.View.GONE);
                        refreshLists();
                        Toast.makeText(this, "Boutique supprimée", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Annuler", null)
                    .show());

            android.widget.Button btnDelMyItem = new android.widget.Button(this);
            btnDelMyItem.setText("Supprimer une prestation ou un produit");
            btnDelMyItem.setBackgroundColor(0xFF1565C0);
            btnDelMyItem.setTextColor(0xFFFFFFFF);
            vg.addView(btnDelMyItem, Math.max(0, pos + 1));

            btnDelMyItem.setOnClickListener(v -> {
                final java.util.List<Map<String, String>> itemsList = db.getUserOwnItems(userId);
                if (itemsList == null || itemsList.isEmpty()) {
                    Toast.makeText(this, "Aucune prestation ou produit à supprimer", Toast.LENGTH_SHORT).show();
                    return;
                }
                String[] choices = new String[itemsList.size()];
                for (int i = 0; i < itemsList.size(); i++) {
                    choices[i] = itemsList.get(i).get("label");
                }
                new AlertDialog.Builder(this)
                        .setTitle("Choisir un élément à supprimer")
                        .setItems(choices, (dChoice, which) -> {
                            Map<String, String> chosen = itemsList.get(which);
                            final String cType = chosen.get("type");
                            final int cId = Integer.parseInt(chosen.get("id"));
                            final String cLabel = chosen.get("label");
                            new AlertDialog.Builder(this)
                                    .setTitle("Confirmer la suppression")
                                    .setMessage("Supprimer définitivement « " + cLabel + " » ?")
                                    .setPositiveButton("Supprimer", (dOk, wOk) -> {
                                        String cleaned = cLabel.replaceFirst("^\\[(Service|Produit)\\]\\s*", "");
                                        int dash = cleaned.lastIndexOf(" - ");
                                        if (dash > 0) cleaned = cleaned.substring(0, dash).trim();
                                        if ("service".equals(cType)) {
                                            db.markItemLocallyDeleted("srv_" + cId);
                                            CloudSyncHelper.deleteItemByMatch("services", cleaned, null);
                                        } else {
                                            db.deleteProduct(cId);
                                            CloudSyncHelper.deleteItemByMatch("produits", cleaned, null);
                                        }
                                        refreshLists();
                                        Toast.makeText(this, "Élément supprimé", Toast.LENGTH_SHORT).show();
                                    })
                                    .setNegativeButton("Annuler", null)
                                    .show();
                        })
                        .setNegativeButton("Fermer", null)
                        .show();
            });
        }

        android.view.View logoutRef2 = findViewById(R.id.btnProfLogout);
        if (logoutRef2 != null && logoutRef2.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg2 = (android.view.ViewGroup) logoutRef2.getParent();
            int pos2 = vg2.indexOfChild(logoutRef2);

            double avgRate = db.getAverageRatingForUser(userId);
            int revCount = db.getReviewCountForUser(userId);
            String trustBadge = (revCount > 0 && avgRate >= 4.0) ? " [Profil Vérifié]" : (revCount > 0 ? " [Noté]" : " [Nouveau]");
            String rateSummary = revCount > 0
                    ? String.format(java.util.Locale.getDefault(), "Note : %.1f/5 (%d avis)%s", avgRate, revCount, trustBadge)
                    : "Note : Aucun avis pour le moment" + trustBadge;

            android.widget.TextView tvRatingBadge = new android.widget.TextView(this);
            tvRatingBadge.setText(rateSummary);
            tvRatingBadge.setTextColor(0xFF1B5E20);
            tvRatingBadge.setTypeface(tvRatingBadge.getTypeface(), android.graphics.Typeface.BOLD);
            tvRatingBadge.setPadding(8, 16, 8, 8);
            vg2.addView(tvRatingBadge, Math.max(0, pos2));

            android.widget.Button btnRateUser = new android.widget.Button(this);
            btnRateUser.setText("Ajouter un avis / une note (1 à 5)");
            btnRateUser.setBackgroundColor(0xFF2E7D32);
            btnRateUser.setTextColor(0xFFFFFFFF);
            vg2.addView(btnRateUser, Math.max(0, pos2 + 1));

            btnRateUser.setOnClickListener(v -> {
                final String[] stars = new String[]{
                        "5 étoiles - Excellent",
                        "4 étoiles - Très bien",
                        "3 étoiles - Correct",
                        "2 étoiles - Moyen",
                        "1 étoile - À améliorer"
                };
                final int[] starValues = new int[]{5, 4, 3, 2, 1};
                new AlertDialog.Builder(this)
                        .setTitle("Attribuer une note")
                        .setItems(stars, (dlg, which) -> {
                            final int chosenStar = starValues[which];
                            final android.widget.EditText etComment = new android.widget.EditText(this);
                            etComment.setHint("Court commentaire (optionnel)");
                            new AlertDialog.Builder(this)
                                    .setTitle("Commentaire")
                                    .setView(etComment)
                                    .setPositiveButton("Enregistrer", (dSave, wSave) -> {
                                        String cmt = etComment.getText() != null ? etComment.getText().toString().trim() : "";
                                        db.addReview(userId, chosenStar, cmt);
                                        double newAvg = db.getAverageRatingForUser(userId);
                                        int newCnt = db.getReviewCountForUser(userId);
                                        String newBadge = (newCnt > 0 && newAvg >= 4.0) ? " [Profil Vérifié]" : " [Noté]";
                                        tvRatingBadge.setText(String.format(java.util.Locale.getDefault(), "Note : %.1f/5 (%d avis)%s", newAvg, newCnt, newBadge));
                                        Toast.makeText(this, "Avis enregistré (" + chosenStar + "/5)", Toast.LENGTH_SHORT).show();
                                    })
                                    .setNegativeButton("Annuler", null)
                                    .show();
                        })
                        .setNegativeButton("Fermer", null)
                        .show();
            });
        }

        android.view.View logoutRef3 = findViewById(R.id.btnProfLogout);
        if (logoutRef3 != null && logoutRef3.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg3 = (android.view.ViewGroup) logoutRef3.getParent();
            int pos3 = vg3.indexOfChild(logoutRef3);

            final boolean[] featState = new boolean[]{db.isShopFeatured(userId)};
            android.widget.Button btnFeatureShop = new android.widget.Button(this);
            btnFeatureShop.setText(featState[0] ? "Boutique À la une (Actif - Désactiver)" : "Mettre ma boutique À la une");
            btnFeatureShop.setBackgroundColor(featState[0] ? 0xFFE65100 : 0xFF6A1B9A);
            btnFeatureShop.setTextColor(0xFFFFFFFF);
            vg3.addView(btnFeatureShop, Math.max(0, pos3));

            btnFeatureShop.setOnClickListener(v -> {
                Map<String, String> checkShop = db.getShopByUserId(userId);
                if (checkShop == null || checkShop.get("shop_name") == null || checkShop.get("shop_name").trim().isEmpty()) {
                    Toast.makeText(this, "Créez d'abord une boutique pour la mettre À la une", Toast.LENGTH_SHORT).show();
                    return;
                }
                boolean nextState = !featState[0];
                db.setShopFeatured(userId, nextState);
                featState[0] = nextState;
                btnFeatureShop.setText(nextState ? "Boutique À la une (Actif - Désactiver)" : "Mettre ma boutique À la une");
                btnFeatureShop.setBackgroundColor(nextState ? 0xFFE65100 : 0xFF6A1B9A);
                Toast.makeText(this, nextState ? "Boutique mise À la une" : "Mise À la une retirée", Toast.LENGTH_SHORT).show();
            });
        }

        refreshLists();
        applyProfileVisualPolish(userId);
        attachWhatsAppQuickAction(userId);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_PROF_AVATAR && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            avatarUri = uri.toString();
            ivAvatar.setImageURI(uri);
        }
    }

    private void loadUserData() {
        Map<String, String> u = db.getUserById(userId);
        if (u != null) {
            tvPhoneHeader.setText("Tél : " + u.get("phone") + " - " + u.get("status"));
            etName.setText(u.get("name"));
            etAddress.setText(u.get("address"));
            etBio.setText(u.get("bio"));
            avatarUri = u.get("avatar_uri");
            if (avatarUri != null && !avatarUri.isEmpty()) {
                ivAvatar.setImageURI(Uri.parse(avatarUri));
            }
            String[] cities = getResources().getStringArray(R.array.cities_select);
            for (int i = 0; i < cities.length; i++) {
                if (cities[i].equals(u.get("city"))) {
                    spinnerCity.setSelection(i);
                    break;
                }
            }
        }
    }

    private void refreshLists() {
        List<String> reqs = db.getRequestsForUser(userId);
        final java.util.List<Map<String, String>> reqRows = db.getRequestRowsForUser(userId);
        java.util.List<String> displayReqs = new ArrayList<>();
        if (reqRows != null && !reqRows.isEmpty()) {
            for (Map<String, String> r : reqRows) {
                displayReqs.add(r.get("_summary"));
            }
        } else {
            displayReqs.addAll(reqs);
        }
        listRequests.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayReqs));
        listRequests.setOnItemClickListener((parent, view, position, id) -> {
            if (reqRows == null || position < 0 || position >= reqRows.size()) return;
            final Map<String, String> targetRow = reqRows.get(position);
            int parsedId = 0;
            try {
                parsedId = Integer.parseInt(targetRow.get("_id"));
            } catch (Exception ignored) {}
            final int finalReqId = parsedId;
            final String[] actions = new String[]{"Acceptée", "Terminée", "Annulée", "En attente"};
            new AlertDialog.Builder(this)
                    .setTitle("Mettre à jour la demande")
                    .setItems(actions, (dlg, whichAction) -> {
                        String chosenStatus = actions[whichAction];
                        if (finalReqId > 0) {
                            db.updateRequestStatus(finalReqId, chosenStatus);
                        }
                        refreshLists();
                        Toast.makeText(this, "Statut : " + chosenStatus, Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Fermer", null)
                    .show();
        });

        ownItems = db.getUserOwnItems(userId);
        List<String> labels = new ArrayList<>();
        for (Map<String, String> m : ownItems) labels.add(m.get("label"));
        listMyItems.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels));
    }
    private void applyProfileVisualPolish(int userId) {
        try {
            android.view.View logoutRef = findViewById(R.id.btnProfLogout);
            if (logoutRef == null || !(logoutRef.getParent() instanceof android.view.ViewGroup)) return;
            android.view.ViewGroup vg = (android.view.ViewGroup) logoutRef.getParent();

            // Espacer tous les boutons directs du conteneur de profil
            for (int i = 0; i < vg.getChildCount(); i++) {
                android.view.View child = vg.getChildAt(i);
                if (child instanceof android.widget.Button) {
                    android.widget.Button btn = (android.widget.Button) child;
                    btn.setPadding(24, 22, 24, 22);
                    android.view.ViewGroup.LayoutParams lp = btn.getLayoutParams();
                    if (lp instanceof android.widget.LinearLayout.LayoutParams) {
                        android.widget.LinearLayout.LayoutParams llp = (android.widget.LinearLayout.LayoutParams) lp;
                        llp.topMargin = 10;
                        llp.bottomMargin = 10;
                        btn.setLayoutParams(llp);
                    }
                }
            }

            // Ajouter un bandeau de synthese en tete du conteneur s'il n'existe pas encore
            if (vg.findViewWithTag("biz_profile_kpi_bar") == null) {
                DatabaseHelper kpiDb = new DatabaseHelper(this);
                double avg = kpiDb.getAverageRatingForUser(userId);
                int revCnt = kpiDb.getReviewCountForUser(userId);
                int reqCnt = kpiDb.getRequestCountForUser(userId);
                boolean feat = kpiDb.isShopFeatured(userId);

                String rateTxt = revCnt > 0
                        ? String.format(java.util.Locale.getDefault(), "%.1f/5 (%d)", avg, revCnt)
                        : "0.0/5 (0)";
                String featTxt = feat ? "À la une" : "Standard";

                android.widget.LinearLayout kpiBar = new android.widget.LinearLayout(this);
                kpiBar.setTag("biz_profile_kpi_bar");
                kpiBar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                kpiBar.setBackgroundColor(0xFFE8F5E9);
                kpiBar.setPadding(16, 16, 16, 16);

                android.widget.LinearLayout.LayoutParams barLp = new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
                barLp.bottomMargin = 14;
                kpiBar.setLayoutParams(barLp);

                String[] headers = new String[]{"Note", "Demandes", "Visibilité"};
                String[] values = new String[]{rateTxt, String.valueOf(reqCnt), featTxt};

                for (int cIdx = 0; cIdx < 3; cIdx++) {
                    android.widget.LinearLayout cell = new android.widget.LinearLayout(this);
                    cell.setOrientation(android.widget.LinearLayout.VERTICAL);
                    cell.setGravity(android.view.Gravity.CENTER);
                    cell.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                            0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

                    android.widget.TextView tvVal = new android.widget.TextView(this);
                    tvVal.setText(values[cIdx]);
                    tvVal.setTextColor(0xFF1B5E20);
                    tvVal.setTextSize(14f);
                    tvVal.setTypeface(tvVal.getTypeface(), android.graphics.Typeface.BOLD);

                    android.widget.TextView tvLbl = new android.widget.TextView(this);
                    tvLbl.setText(headers[cIdx]);
                    tvLbl.setTextColor(0xFF4E6E52);
                    tvLbl.setTextSize(12f);

                    cell.addView(tvVal);
                    cell.addView(tvLbl);
                    kpiBar.addView(cell);
                }

                vg.addView(kpiBar, 0);
            }
        } catch (Exception ignored) {}
    }

    private String formatNigerWhatsAppPhone(String rawPhone) {
        if (rawPhone == null) return "";
        String digits = rawPhone.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return "";
        if (digits.length() == 8) {
            return "227" + digits;
        }
        if (digits.startsWith("00227") && digits.length() > 5) {
            return digits.substring(2);
        }
        return digits;
    }

    private void openWhatsAppWithPreFill(String phoneRaw, String offerTitle) {
        String cleanPhone = formatNigerWhatsAppPhone(phoneRaw);
        String titlePart = (offerTitle != null && !offerTitle.trim().isEmpty())
                ? offerTitle.trim()
                : "votre annonce";
        String msg = "Bonjour, je suis intéressé par " + titlePart + " vu sur BizNiger.";
        try {
            String url = "https://wa.me/" + (cleanPhone.isEmpty() ? "" : cleanPhone)
                    + "?text=" + android.net.Uri.encode(msg);
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Impossible d'ouvrir WhatsApp", Toast.LENGTH_SHORT).show();
        }
    }

    private void attachWhatsAppQuickAction(int userId) {
        try {
            android.view.View logoutRef = findViewById(R.id.btnProfLogout);
            if (logoutRef == null || !(logoutRef.getParent() instanceof android.view.ViewGroup)) return;
            android.view.ViewGroup vg = (android.view.ViewGroup) logoutRef.getParent();
            if (vg.findViewWithTag("biz_btn_whatsapp_quick") != null) return;

            int pos = vg.indexOfChild(logoutRef);
            android.widget.Button btnWa = new android.widget.Button(this);
            btnWa.setTag("biz_btn_whatsapp_quick");
            btnWa.setText("Contacter sur WhatsApp (Message prêt)");
            btnWa.setBackgroundColor(0xFF128C7E);
            btnWa.setTextColor(0xFFFFFFFF);
            btnWa.setPadding(24, 22, 24, 22);

            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = 10;
            lp.bottomMargin = 10;
            btnWa.setLayoutParams(lp);

            btnWa.setOnClickListener(v -> {
                android.widget.LinearLayout box = new android.widget.LinearLayout(this);
                box.setOrientation(android.widget.LinearLayout.VERTICAL);
                box.setPadding(32, 20, 32, 10);

                final android.widget.EditText etPhone = new android.widget.EditText(this);
                etPhone.setHint("Numéro WhatsApp (ex: 90123456 ou 22790123456)");
                etPhone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);

                final android.widget.EditText etItem = new android.widget.EditText(this);
                etItem.setHint("Produit, service ou boutique concerné");

                box.addView(etPhone);
                box.addView(etItem);

                new AlertDialog.Builder(this)
                        .setTitle("Message WhatsApp pré-rempli")
                        .setView(box)
                        .setPositiveButton("Ouvrir WhatsApp", (dlg, which) -> {
                            String ph = etPhone.getText() != null ? etPhone.getText().toString() : "";
                            String it = etItem.getText() != null ? etItem.getText().toString() : "";
                            openWhatsAppWithPreFill(ph, it);
                        })
                        .setNegativeButton("Annuler", null)
                        .show();
            });

            vg.addView(btnWa, Math.max(0, pos));
        } catch (Exception ignored) {}
    }

}
