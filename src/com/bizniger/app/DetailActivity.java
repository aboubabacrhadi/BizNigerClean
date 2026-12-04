package com.bizniger.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Map;

public class DetailActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        String badge = getIntent().getStringExtra("badge");
        String title = getIntent().getStringExtra("title");
        String price = getIntent().getStringExtra("price");
        String owner = getIntent().getStringExtra("owner");
        String desc = getIntent().getStringExtra("desc");
        String photoUri = getIntent().getStringExtra("photo_uri");
        int targetUserId = getIntent().getIntExtra("target_user_id", -1);
        String itemType = getIntent().getStringExtra("item_type");

        findViewById(R.id.btnDetailBack).setOnClickListener(v -> finish());

        ImageView iv = findViewById(R.id.ivDetailImage);
        if (photoUri != null && !photoUri.isEmpty()) {
            iv.setImageURI(Uri.parse(photoUri));
        } else {
            iv.setImageResource(R.drawable.app_logo);
        }

        ((TextView) findViewById(R.id.tvDetailBadge)).setText(badge);
        ((TextView) findViewById(R.id.tvDetailTitle)).setText(title);
        ((TextView) findViewById(R.id.tvDetailPrice)).setText(price);
        ((TextView) findViewById(R.id.tvDetailOwner)).setText(owner);
        ((TextView) findViewById(R.id.tvDetailDesc)).setText(desc);

        final String reactionKey = (title != null && !title.trim().isEmpty())
                ? (targetUserId + "_" + title.trim().toLowerCase().replaceAll("[^a-z0-9]+", "_"))
                : String.valueOf(targetUserId);

        android.view.View reqBtn = findViewById(R.id.btnDetailRequest);
        if (reqBtn != null && reqBtn.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup parent = (android.view.ViewGroup) reqBtn.getParent();
            int idx = parent.indexOfChild(reqBtn);

            android.widget.LinearLayout rxBar = new android.widget.LinearLayout(this);
            rxBar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            rxBar.setPadding(0, 16, 0, 12);

            final android.widget.Button btnLike = new android.widget.Button(this);
            btnLike.setText("J'aime");

            android.widget.Button btnComment = new android.widget.Button(this);
            btnComment.setText("Avis");

            final android.widget.TextView tvReactions = new android.widget.TextView(this);
            tvReactions.setPadding(0, 8, 0, 16);
            tvReactions.setText("Réactions : chargement...");

            rxBar.addView(btnLike);
            rxBar.addView(btnComment);

            parent.addView(rxBar, idx + 1);
            parent.addView(tvReactions, idx + 2);

            java.lang.Runnable refreshReactions = new java.lang.Runnable() {
                @Override
                public void run() {
                    CloudSyncHelper.fetchItems("boutiques", new CloudSyncHelper.DataCallback() {
                        @Override
                        public void onSuccess(java.util.List<org.json.JSONObject> items) {
                            int likes = 0;
                            final StringBuilder sb = new StringBuilder();
                            for (org.json.JSONObject obj : items) {
                                String cid = obj.optString("cloudId", "");
                                String nm = obj.optString("name", obj.optString("title", ""));
                                boolean match = cid.equalsIgnoreCase(reactionKey)
                                        || (!nm.isEmpty() && title != null && nm.equalsIgnoreCase(title.trim()));
                                if (match) {
                                    org.json.JSONArray arr = CloudSyncHelper.extractReactions(obj);
                                    for (int i = 0; i < arr.length(); i++) {
                                        org.json.JSONObject r = arr.optJSONObject(i);
                                        if (r == null) continue;
                                        String tp = r.optString("type", "comment");
                                        String author = r.optString("authorName", "Membre");
                                        String cmt = r.optString("comment", "").trim();
                                        if ("like".equals(tp)) {
                                            likes++;
                                        } else if (!cmt.isEmpty()) {
                                            if (sb.length() > 0) sb.append("\n");
                                            sb.append("• ").append(author).append(" : ").append(cmt);
                                        }
                                    }
                                }
                            }
                            final int finalLikes = likes;
                            final String listTxt = sb.length() > 0 ? sb.toString() : "Aucun avis pour le moment.";
                            runOnUiThread(() -> {
                                btnLike.setText("J'aime (" + finalLikes + ")");
                                tvReactions.setText("Avis & réactions :\n" + listTxt);
                            });
                        }

                        @Override
                        public void onError(String errorMessage) {
                            runOnUiThread(() -> tvReactions.setText("Réactions indisponibles hors ligne."));
                        }
                    });
                }
            };
            refreshReactions.run();

            btnLike.setOnClickListener(lv -> {
                DatabaseHelper dbRx = new DatabaseHelper(this);
                int curId = getSharedPreferences("bizniger_session", MODE_PRIVATE).getInt("user_id", -1);
                Map<String, String> me = curId != -1 ? dbRx.getUserById(curId) : null;
                try {
                    org.json.JSONObject rx = new org.json.JSONObject();
                    rx.put("authorId", curId);
                    rx.put("authorName", me != null && me.get("name") != null ? me.get("name") : "Client");
                    rx.put("type", "like");
                    rx.put("timestamp", System.currentTimeMillis());
                    CloudSyncHelper.addReaction("boutiques", reactionKey, rx, new CloudSyncHelper.ActionCallback() {
                        @Override
                        public void onSuccess(String response) {
                            runOnUiThread(() -> {
                                Toast.makeText(DetailActivity.this, "Like enregistré !", Toast.LENGTH_SHORT).show();
                                refreshReactions.run();
                            });
                        }

                        @Override
                        public void onError(String errorMessage) {
                            runOnUiThread(() -> Toast.makeText(DetailActivity.this, "Erreur like : " + errorMessage, Toast.LENGTH_SHORT).show());
                        }
                    });
                } catch (Exception ignored) {}
            });

            btnComment.setOnClickListener(cv -> {
                final EditText etCmt = new EditText(this);
                etCmt.setHint("Écrire un avis sur cette boutique...");
                new AlertDialog.Builder(this)
                        .setTitle("Laisser un avis")
                        .setView(etCmt)
                        .setPositiveButton("Publier", (d, w) -> {
                            String txt = etCmt.getText().toString().trim();
                            if (txt.isEmpty()) return;
                            DatabaseHelper dbRx = new DatabaseHelper(this);
                            int curId = getSharedPreferences("bizniger_session", MODE_PRIVATE).getInt("user_id", -1);
                            Map<String, String> me = curId != -1 ? dbRx.getUserById(curId) : null;
                            try {
                                org.json.JSONObject rx = new org.json.JSONObject();
                                rx.put("authorId", curId);
                                rx.put("authorName", me != null && me.get("name") != null ? me.get("name") : "Client");
                                rx.put("type", "comment");
                                rx.put("comment", txt);
                                rx.put("timestamp", System.currentTimeMillis());
                                CloudSyncHelper.addReaction("boutiques", reactionKey, rx, new CloudSyncHelper.ActionCallback() {
                                    @Override
                                    public void onSuccess(String response) {
                                        runOnUiThread(() -> {
                                            Toast.makeText(DetailActivity.this, "Avis publié !", Toast.LENGTH_SHORT).show();
                                            refreshReactions.run();
                                        });
                                    }

                                    @Override
                                    public void onError(String errorMessage) {
                                        runOnUiThread(() -> Toast.makeText(DetailActivity.this, "Erreur avis : " + errorMessage, Toast.LENGTH_SHORT).show());
                                    }
                                });
                            } catch (Exception ignored) {}
                        })
                        .setNegativeButton("Annuler", null)
                        .show();
            });
        }

        findViewById(R.id.btnDetailRequest).setOnClickListener(v -> {
            final EditText etMsg = new EditText(this);
            etMsg.setHint("Votre message ou détails de commande...");
            new AlertDialog.Builder(this)
                    .setTitle(itemType + " : " + title)
                    .setView(etMsg)
                    .setPositiveButton("Envoyer", (d, w) -> {
                        DatabaseHelper db = new DatabaseHelper(this);
                        int currentId = getSharedPreferences("bizniger_session", MODE_PRIVATE).getInt("user_id", -1);
                        Map<String, String> me = currentId != -1 ? db.getUserById(currentId) : null;
                        String senderName = me != null ? me.get("name") : "Client";
                        String senderPhone = me != null ? me.get("phone") : "";
                        String msg = etMsg.getText().toString().trim();
                        if (msg.isEmpty()) msg = "Intéressé par : " + title;
                        db.addRequest(targetUserId, senderName, senderPhone, itemType, title, msg);
                        try {
                            org.json.JSONObject rx = new org.json.JSONObject();
                            rx.put("targetUserId", targetUserId);
                            rx.put("senderName", senderName);
                            rx.put("senderPhone", senderPhone);
                            rx.put("itemType", itemType != null ? itemType : "");
                            rx.put("title", title != null ? title : "");
                            rx.put("message", msg);
                            rx.put("timestamp", System.currentTimeMillis());
                            String safeTitle = (title != null && !title.trim().isEmpty()) ? title : String.valueOf(targetUserId);
                            CloudSyncHelper.addReaction("demandes", safeTitle, rx, null);
                        } catch (Exception ignored) {
                        }
                        Toast.makeText(this, "Demande envoyée !", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        });
    }
}
