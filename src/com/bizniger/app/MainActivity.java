package com.bizniger.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private android.os.Handler promoAutoHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable promoAutoRunnable;
    private int promoCurrentIndex = 0;


    private static final int PICK_PRODUCT_PHOTO = 202;

    private DatabaseHelper db;
    private int currentUserId = -1;
    private Map<String, String> currentUser;

    private TextView tvHeaderUser;
    private Button btnOpenProfile, navTabServices, navTabShop, navTabPublish;
    private LinearLayout tabServicesContainer, tabShopContainer;
    private ScrollView tabPublishContainer;

    private EditText etSearchService, etSearchProduct;
    private Spinner spinnerSvcCat, spinnerSvcCity, spinnerProdCat, spinnerProdCity;
    private ListView listServices, listProducts;

    private EditText etNewSvcTitle, etNewSvcPrice, etNewSvcDesc;
    private Spinner spinnerNewSvcCat;
    private Button btnPublishSvc;

    private EditText etShopName, etShopDesc;
    private Button btnSaveShop, btnPickProdPhoto, btnPublishProd;
    private ImageView ivNewProdPhoto;
    private EditText etNewProdName, etNewProdPrice, etNewProdDesc;
    private Spinner spinnerNewProdCat;
    private String selectedProductPhotoUri = "";

    private List<Map<String, String>> servicesData = new ArrayList<>();
    private List<Map<String, String>> productsData = new ArrayList<>();
    private ServiceAdapter serviceAdapter;
    private ProductAdapter productAdapter;
    private String bizStockFilterMode = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new DatabaseHelper(this);
        SharedPreferences prefs = getSharedPreferences("bizniger_session", MODE_PRIVATE);
        currentUserId = prefs.getInt("user_id", -1);
        if (currentUserId == -1) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        tvHeaderUser = findViewById(R.id.tvHeaderUser);
        btnOpenProfile = findViewById(R.id.btnOpenProfile);
        navTabServices = findViewById(R.id.navTabServices);
        navTabShop = findViewById(R.id.navTabShop);
        navTabPublish = findViewById(R.id.navTabPublish);

        tabServicesContainer = findViewById(R.id.tabServicesContainer);
        tabShopContainer = findViewById(R.id.tabShopContainer);
        attachShopSubscriptionBanner();
        attachWelcomePromoCarousel();
        attachShopStockFilterBar();
        tabPublishContainer = findViewById(R.id.tabPublishContainer);

        etSearchService = findViewById(R.id.etSearchService);
        spinnerSvcCat = findViewById(R.id.spinnerServiceCatFilter);
        spinnerSvcCity = findViewById(R.id.spinnerServiceCityFilter);
        listServices = findViewById(R.id.listServices);

        etSearchProduct = findViewById(R.id.etSearchProduct);
        spinnerProdCat = findViewById(R.id.spinnerProductCatFilter);
        spinnerProdCity = findViewById(R.id.spinnerProductCityFilter);
        listProducts = findViewById(R.id.listProducts);

        etNewSvcTitle = findViewById(R.id.etNewServiceTitle);
        spinnerNewSvcCat = findViewById(R.id.spinnerNewServiceCat);
        etNewSvcPrice = findViewById(R.id.etNewServicePrice);
        etNewSvcDesc = findViewById(R.id.etNewServiceDesc);
        btnPublishSvc = findViewById(R.id.btnPublishNewService);

        etShopName = findViewById(R.id.etShopName);
        etShopDesc = findViewById(R.id.etShopDesc);
        btnSaveShop = findViewById(R.id.btnSaveShop);
        ivNewProdPhoto = findViewById(R.id.ivNewProductPhoto);
        btnPickProdPhoto = findViewById(R.id.btnPickProductPhoto);
        etNewProdName = findViewById(R.id.etNewProductName);
        spinnerNewProdCat = findViewById(R.id.spinnerNewProductCat);
        etNewProdPrice = findViewById(R.id.etNewProductPrice);
        etNewProdDesc = findViewById(R.id.etNewProductDesc);
        btnPublishProd = findViewById(R.id.btnPublishNewProduct);

        spinnerSvcCat.setAdapter(ArrayAdapter.createFromResource(this, R.array.service_categories_filter, android.R.layout.simple_spinner_dropdown_item));
        spinnerSvcCity.setAdapter(ArrayAdapter.createFromResource(this, R.array.cities_filter, android.R.layout.simple_spinner_dropdown_item));
        spinnerProdCat.setAdapter(ArrayAdapter.createFromResource(this, R.array.shop_categories_filter, android.R.layout.simple_spinner_dropdown_item));
        spinnerProdCity.setAdapter(ArrayAdapter.createFromResource(this, R.array.cities_filter, android.R.layout.simple_spinner_dropdown_item));
        spinnerNewSvcCat.setAdapter(ArrayAdapter.createFromResource(this, R.array.service_categories_publish, android.R.layout.simple_spinner_dropdown_item));
        spinnerNewProdCat.setAdapter(ArrayAdapter.createFromResource(this, R.array.shop_categories_publish, android.R.layout.simple_spinner_dropdown_item));

        serviceAdapter = new ServiceAdapter();
        productAdapter = new ProductAdapter();
        listServices.setAdapter(serviceAdapter);
        listProducts.setAdapter(productAdapter);

        btnOpenProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        if (tabShopContainer != null && tabShopContainer.findViewWithTag("shop_finance_panel") == null) {
            android.widget.LinearLayout panel = new android.widget.LinearLayout(this);
            panel.setTag("shop_finance_panel");
            panel.setOrientation(android.widget.LinearLayout.VERTICAL);
            panel.setPadding(16, 12, 16, 12);
            panel.setBackgroundColor(0xFFF3F6F4);

            android.widget.TextView tvStats = new android.widget.TextView(this);
            tvStats.setTag("shop_finance_stats");
            tvStats.setTextSize(14f);
            tvStats.setTextColor(0xFF111827);
            panel.addView(tvStats);

            android.widget.LinearLayout row1 = new android.widget.LinearLayout(this);
            row1.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            android.widget.Button btnGain = new android.widget.Button(this);
            btnGain.setText("+ Gain");
            btnGain.setOnClickListener(v -> showAddLedgerEntryDialog("GAIN"));
            android.widget.Button btnExp = new android.widget.Button(this);
            btnExp.setText("- Dépense");
            btnExp.setOnClickListener(v -> showAddLedgerEntryDialog("DEPENSE"));
            row1.addView(btnGain);
            row1.addView(btnExp);
            panel.addView(row1);

            android.widget.LinearLayout row2 = new android.widget.LinearLayout(this);
            row2.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            android.widget.Button btnJournal = new android.widget.Button(this);
            btnJournal.setText("Journal");
            btnJournal.setOnClickListener(v -> showShopLedgerDialog());
            android.widget.Button btnWaBilan = new android.widget.Button(this);
            btnWaBilan.setText("WhatsApp");
            btnWaBilan.setOnClickListener(v -> shareShopLedgerWhatsapp());
            row2.addView(btnJournal);
            row2.addView(btnWaBilan);
            panel.addView(row2);

            tabShopContainer.addView(panel, 0);
            refreshShopFinancePanel();
        }

        if (btnOpenProfile != null && btnOpenProfile.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup profParent = (android.view.ViewGroup) btnOpenProfile.getParent();
            if (profParent.findViewWithTag("btn_mes_recus") == null) {
                android.widget.Button btnReceipts = new android.widget.Button(this);
                btnReceipts.setTag("btn_mes_recus");
                btnReceipts.setText("Mes Reçus");
                btnReceipts.setOnClickListener(v -> showReceiptsHistoryDialog());
                int pIdx = profParent.indexOfChild(btnOpenProfile);
                profParent.addView(btnReceipts, pIdx >= 0 ? pIdx : 0);
            }
        }


        navTabServices.setOnClickListener(v -> selectTab(0));
        navTabShop.setOnClickListener(v -> selectTab(1));
        navTabPublish.setOnClickListener(v -> selectTab(2));

        etSearchService.addTextChangedListener(new SimpleWatcher(this::loadServices));
        etSearchProduct.addTextChangedListener(new SimpleWatcher(this::loadProducts));

        AdapterView.OnItemSelectedListener svcFilterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                try {
            db.purgeDefinitiveTarget("HadiShop", "Samsung");
            CloudSyncHelper.deleteItemByMatch("produits", "Samsung", null);
            CloudSyncHelper.deleteItemByMatch("produits", "HadiShop", null);
            CloudSyncHelper.deleteItemByMatch("boutiques", "HadiShop", null);
            CloudSyncHelper.deleteItemByMatch("shops", "HadiShop", null);
        } catch (Exception ignored) {}
        loadServices();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        spinnerSvcCat.setOnItemSelectedListener(svcFilterListener);
        spinnerSvcCity.setOnItemSelectedListener(svcFilterListener);

        AdapterView.OnItemSelectedListener prodFilterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadProducts();
        loadCloudShops();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        spinnerProdCat.setOnItemSelectedListener(prodFilterListener);
        spinnerProdCity.setOnItemSelectedListener(prodFilterListener);

        btnPublishSvc.setOnClickListener(v -> publishNewService());
        btnSaveShop.setOnClickListener(v -> saveUserShop());

        btnPickProdPhoto.setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_PICK);
            pick.setType("image/*");
            startActivityForResult(pick, PICK_PRODUCT_PHOTO);
        });

        btnPublishProd.setOnClickListener(v -> publishNewProduct());
        checkForAppUpdate();
    }

    @Override
    protected void onResume() {
        attachShopSubscriptionBanner();
        scrubDeletedServicesDeep();
        filterDeletedFromViews();
        applyFeaturedShopsBadgeAndOrder();
        super.onResume();
        SharedPreferences prefs = getSharedPreferences("bizniger_session", MODE_PRIVATE);
        currentUserId = prefs.getInt("user_id", -1);
        if (currentUserId == -1) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        currentUser = db.getUserById(currentUserId);
        if (currentUser != null) {
            tvHeaderUser.setText(currentUser.get("name") + " - " + currentUser.get("city"));
    }
        Map<String, String> shop = db.getShopByUserId(currentUserId);
        if (shop != null) {
            etShopName.setText(shop.get("shop_name"));
            etShopDesc.setText(shop.get("shop_desc"));
        }
        loadServices();
        loadProducts();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_PRODUCT_PHOTO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            selectedProductPhotoUri = uri.toString();
            ivNewProdPhoto.setImageURI(uri);
        }
    }

    private void selectTab(int index) {
        tabServicesContainer.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        tabShopContainer.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        tabPublishContainer.setVisibility(index == 2 ? View.VISIBLE : View.GONE);

        navTabServices.setBackgroundTintList(getColorStateList(index == 0 ? R.color.primary : R.color.navy_dark));
        navTabShop.setBackgroundTintList(getColorStateList(index == 1 ? R.color.primary : R.color.navy_dark));
        navTabPublish.setBackgroundTintList(getColorStateList(index == 2 ? R.color.primary_dark : R.color.navy_dark));

        if (index == 0) loadServices();
        if (index == 1) loadProducts();
    }

    private void loadServices() {
        String q = etSearchService.getText().toString();
        String cat = spinnerSvcCat.getSelectedItem() != null ? spinnerSvcCat.getSelectedItem().toString() : "Toutes les prestations";
        String city = spinnerSvcCity.getSelectedItem() != null ? spinnerSvcCity.getSelectedItem().toString() : "Toutes les villes";
        servicesData = db.getFilteredServices(q, cat, city);
        stripDeletedFromServicesList();
        serviceAdapter.notifyDataSetChanged();
        final String fq = q.trim().toLowerCase();
        final String fcat = cat;
        final String fcity = city;
        CloudSyncHelper.fetchItems("services", new CloudSyncHelper.DataCallback() {
            @Override
            public void onSuccess(java.util.List<org.json.JSONObject> items) {
                final ArrayList remoteList = new ArrayList();
                for (org.json.JSONObject obj : items) {
                    String t = obj.optString("title", "");
                    String c = obj.optString("category", "");
                    String ci = obj.optString("city", "");
                    String pr = obj.optString("price", "");
                    String de = obj.optString("description", "");
                    String ow = obj.optString("ownerName", "");
                    String ph = obj.optString("phone", "");
                    String uid = String.valueOf(obj.optInt("userId", -1));
                    String cid = obj.optString("cloudId", String.valueOf(System.currentTimeMillis()));
                    if (!fcat.equals("Toutes les prestations") && !c.equalsIgnoreCase(fcat)) continue;
                    if (!fcity.equals("Toutes les villes") && !ci.equalsIgnoreCase(fcity)) continue;
                    if (!fq.isEmpty() && !(t.toLowerCase().contains(fq) || de.toLowerCase().contains(fq) || ow.toLowerCase().contains(fq))) continue;
                    java.util.Map m = new java.util.HashMap();
                    m.put("id", String.valueOf(Math.abs(cid.hashCode())));
                    m.put("user_id", uid);
                    m.put("owner_name", ow);
                    m.put("phone", ph);
                    m.put("seller_phone", ph);
                    m.put("city", ci);
                    m.put("category", c);
                    m.put("title", t);
                    m.put("price", pr);
                    m.put("description", de);
                    remoteList.add(m);
                }
                runOnUiThread(new Runnable() {
                    @Override
                        public void run() {
                            java.util.Set existingKeys = new java.util.HashSet();
                            for (Map existing : servicesData) {
                                existingKeys.add(String.valueOf(existing.get("title")) + "|" + String.valueOf(existing.get("phone")));
                            }
                            for (Object o : remoteList) {
                                Map rm = (Map) o;
                                String rId = rm.get("id") != null ? String.valueOf(rm.get("id")) : "";
                                String rTitle = rm.get("title") != null ? String.valueOf(rm.get("title")) : "";
                                if ("informaticien".equalsIgnoreCase(rTitle.trim())) continue;
                                try {
                                    DatabaseHelper _db = new DatabaseHelper(MainActivity.this);
                                    if (!rId.isEmpty() && _db.isItemLocallyDeleted("srv_" + rId)) continue;
                                    if (!rTitle.isEmpty() && _db.isItemLocallyDeleted("title_" + rTitle.trim().toLowerCase(java.util.Locale.ROOT))) continue;
                                } catch (Exception ignored) {}
                                String rProv = rm.get("provider_name") != null ? String.valueOf(rm.get("provider_name")).trim() : "";
                                if (rProv.isEmpty() || "null".equalsIgnoreCase(rProv)) {
                                    String rOwn = rm.get("owner_name") != null ? String.valueOf(rm.get("owner_name")).trim() : "";
                                    rm.put("provider_name", (!rOwn.isEmpty() && !"null".equalsIgnoreCase(rOwn)) ? rOwn : "Prestataire BizNiger");
                                }
                                String rPh = rm.get("phone") != null ? String.valueOf(rm.get("phone")).trim() : "";
                                if (rPh.isEmpty() || "null".equalsIgnoreCase(rPh)) {
                                    rm.put("phone", "Non renseigné");
                                    rm.put("seller_phone", "Non renseigné");
                                }
                                String rk = String.valueOf(rm.get("title")) + "|" + String.valueOf(rm.get("phone"));
                                if (!existingKeys.contains(rk)) {
                                    servicesData.add(rm);
                                    existingKeys.add(rk);
                                }
                            }
                            serviceAdapter.notifyDataSetChanged();
                        }
                    });
                }
            @Override
            public void onError(String errorMessage) {}
        });
    }

    private String getProductStockKey(Map<String, String> item) {
        if (item == null) return "stock_default";
        String rawId = item.get("id");
        String pName = item.get("name");
        String pPhone = item.get("seller_phone");
        if (pPhone == null || pPhone.isEmpty()) pPhone = item.get("phone");
        if (pPhone == null) pPhone = "";
        return "stock_" + ((rawId != null && !rawId.trim().isEmpty())
                ? rawId.trim()
                : (String.valueOf(pName) + "_" + pPhone));
    }

    private void showEditProductStockDialog(Map<String, String> item) {
        if (item == null) return;
        String prodTitle = item.get("name") != null ? item.get("name") : "Produit";
        String stockKey = getProductStockKey(item);
        android.content.SharedPreferences spSt = getSharedPreferences("bizniger_stock_prefs", MODE_PRIVATE);
        int currentStock = spSt.getInt(stockKey, 5);

        final android.widget.EditText etQty = new android.widget.EditText(this);
        etQty.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        etQty.setText(String.valueOf(currentStock));
        etQty.setSelection(etQty.getText().length());
        etQty.setHint("Nouvelle quantité (ex: 12)");

        new AlertDialog.Builder(this)
                .setTitle("Stock — " + prodTitle)
                .setMessage("Stock actuel : " + currentStock + " (Rupture = 0, Stock bas <= 2)")
                .setView(etQty)
                .setPositiveButton("Valider", (dlgSt, whichSt) -> {
                    String rawQty = etQty.getText().toString().trim();
                    if (rawQty.isEmpty()) return;
                    try {
                        int newQty = Integer.parseInt(rawQty);
                        if (newQty < 0) newQty = 0;
                        spSt.edit().putInt(stockKey, newQty).apply();
                        if (!"ALL".equals(bizStockFilterMode)) {
                            loadProducts();
                        } else if (productAdapter != null) {
                            productAdapter.notifyDataSetChanged();
                        }
                        Toast.makeText(this, "Stock mis à jour : " + newQty + " (" + prodTitle + ")", Toast.LENGTH_SHORT).show();
                    } catch (Exception ignored) {
                        Toast.makeText(this, "Quantité invalide", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private int getStoredProductStock(Map<String, String> item) {
        if (item == null) return 5;
        String rawId = item.get("id");
        String pName = item.get("name");
        String pPhone = item.get("seller_phone");
        if (pPhone == null || pPhone.isEmpty()) pPhone = item.get("phone");
        if (pPhone == null) pPhone = "";
        String key = "stock_" + ((rawId != null && !rawId.trim().isEmpty())
                ? rawId.trim()
                : (String.valueOf(pName) + "_" + pPhone));
        return getSharedPreferences("bizniger_stock_prefs", MODE_PRIVATE).getInt(key, 5);
    }

    private void applyStockFilterToProductsData() {
        if ("ALL".equals(bizStockFilterMode) || productsData == null) return;
        java.util.List<Map<String, String>> filtered = new java.util.ArrayList<>();
        for (Map<String, String> item : productsData) {
            int st = getStoredProductStock(item);
            if ("IN_STOCK".equals(bizStockFilterMode) && st > 0) {
                filtered.add(item);
            } else if ("LOW_STOCK".equals(bizStockFilterMode) && st <= 2) {
                filtered.add(item);
            }
        }
        productsData.clear();
        productsData.addAll(filtered);
        refreshShopSummaryBanner();
    }

    private android.widget.TextView bizSummaryBanner;
    private android.widget.TextView bizServicesSummaryBanner;

    private String getStockFilterLabel(String mode) {
        if ("IN_STOCK".equals(mode)) return "En stock";
        if ("LOW_STOCK".equals(mode)) return "Stock bas / Rupture";
        return "Tous les produits";
    }

    private void refreshServicesSummaryBanner() {
        if (bizServicesSummaryBanner == null) return;
        int cnt = (servicesData != null) ? servicesData.size() : 0;
        String word = (cnt <= 1) ? "prestation" : "prestations";
        String catLbl = (spinnerSvcCat != null && spinnerSvcCat.getSelectedItem() != null)
                ? spinnerSvcCat.getSelectedItem().toString() : "Toutes les prestations";
        String cityLbl = (spinnerSvcCity != null && spinnerSvcCity.getSelectedItem() != null)
                ? spinnerSvcCity.getSelectedItem().toString() : "Toutes les villes";
        bizServicesSummaryBanner.setText(cnt + " " + word + "  •  " + catLbl + "  •  " + cityLbl);
    }

    private void attachServicesFilterBar() {
        if (tabServicesContainer == null || tabServicesContainer.findViewWithTag("biz_services_bar_wrap") != null) return;
        float dens = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout wrap = new android.widget.LinearLayout(this);
        wrap.setTag("biz_services_bar_wrap");
        wrap.setOrientation(android.widget.LinearLayout.VERTICAL);
        android.widget.LinearLayout.LayoutParams lpWrap = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        lpWrap.setMargins((int) (10 * dens), (int) (6 * dens), (int) (10 * dens), (int) (6 * dens));
        wrap.setLayoutParams(lpWrap);

        bizServicesSummaryBanner = new android.widget.TextView(this);
        bizServicesSummaryBanner.setTextSize(12f);
        bizServicesSummaryBanner.setTextColor(0xFF0D47A1);
        bizServicesSummaryBanner.setBackgroundColor(0xFFE3F2FD);
        bizServicesSummaryBanner.setPadding((int) (10 * dens), (int) (6 * dens), (int) (10 * dens), (int) (6 * dens));
        android.widget.LinearLayout.LayoutParams lpBan = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        lpBan.setMargins(0, 0, 0, (int) (6 * dens));
        bizServicesSummaryBanner.setLayoutParams(lpBan);
        wrap.addView(bizServicesSummaryBanner);

        android.widget.Button btnResetSvc = new android.widget.Button(this);
        btnResetSvc.setText("Réinitialiser filtres Services");
        btnResetSvc.setTextSize(12f);
        btnResetSvc.setAllCaps(false);
        btnResetSvc.setSingleLine(true);
        btnResetSvc.setBackgroundColor(0xFF1565C0);
        btnResetSvc.setTextColor(0xFFFFFFFF);
        btnResetSvc.setTypeface(null, android.graphics.Typeface.BOLD);
        btnResetSvc.setPadding((int) (10 * dens), (int) (6 * dens), (int) (10 * dens), (int) (6 * dens));
        btnResetSvc.setOnClickListener(v -> {
            if (etSearchService != null) etSearchService.setText("");
            if (spinnerSvcCat != null && spinnerSvcCat.getAdapter() != null && spinnerSvcCat.getAdapter().getCount() > 0) {
                spinnerSvcCat.setSelection(0);
            }
            if (spinnerSvcCity != null && spinnerSvcCity.getAdapter() != null && spinnerSvcCity.getAdapter().getCount() > 0) {
                spinnerSvcCity.setSelection(0);
            }
            loadServices();
            Toast.makeText(this, "Filtres Services réinitialisés", Toast.LENGTH_SHORT).show();
        });
        wrap.addView(btnResetSvc);

        int idx = Math.min(1, tabServicesContainer.getChildCount());
        tabServicesContainer.addView(wrap, idx);
        refreshServicesSummaryBanner();
    }

    private void checkForAppUpdate() {
        final String updateUrl = "https://raw.githubusercontent.com/aboubabacrhadi/BizNigerClean/main/version.json";
        new Thread(new Runnable() {
            @Override
            public void run() {
                java.net.HttpURLConnection conn = null;
                try {
                    int currentCode = 1;
                    try {
                        android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                        currentCode = pi.versionCode;
                    } catch (Exception ignored) {
                    }
                    java.net.URL url = new java.net.URL(updateUrl);
                    conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(6000);
                    conn.setReadTimeout(6000);
                    conn.setRequestMethod("GET");
                    if (conn.getResponseCode() != 200) return;
                    java.io.BufferedReader br = new java.io.BufferedReader(
                            new java.io.InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line);
                    }
                    br.close();
                    org.json.JSONObject json = new org.json.JSONObject(sb.toString());
                    final int latestCode = json.optInt("latestVersionCode", currentCode);
                    final String latestName = json.optString("latestVersionName", "");
                    final String notes = json.optString("changelog", "Une nouvelle version de BizNiger est disponible.");
                    final String apkUrl = json.optString("apkUrl", "");
                    if (latestCode > currentCode && !apkUrl.isEmpty()) {
                        final int curFinal = currentCode;
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (isFinishing() || isDestroyed()) return;
                                String title = latestName.isEmpty()
                                        ? "Mise à jour disponible (v" + latestCode + ")"
                                        : "Mise à jour disponible (" + latestName + ")";
                                new AlertDialog.Builder(MainActivity.this)
                                        .setTitle(title)
                                        .setMessage(notes + "\n\nVersion actuelle : " + curFinal)
                                        .setPositiveButton("Télécharger", (d, w) -> {
                                            try {
                                                Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(apkUrl));
                                                startActivity(i);
                                            } catch (Exception e) {
                                                Toast.makeText(MainActivity.this, "Impossible d'ouvrir le lien", Toast.LENGTH_SHORT).show();
                                            }
                                        })
                                        .setNegativeButton("Plus tard", null)
                                        .show();
                            }
                        });
                    }
                } catch (Exception ignored) {
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private void refreshShopSummaryBanner() {
        if (bizSummaryBanner == null) return;
        int curM = getSharedPreferences("bizniger_sales_prefs", MODE_PRIVATE).getInt("profit_margin_pct", 25);
        int visCount = (productsData != null) ? productsData.size() : 0;
        String unitWord = (visCount <= 1) ? "article" : "articles";
        String txt = visCount + " " + unitWord + "  •  " + getStockFilterLabel(bizStockFilterMode) + "  •  Marge : " + curM + "%";
        bizSummaryBanner.setText(txt);
    }

    private void styleFilterButtons(android.widget.Button bAll, android.widget.Button bIn, android.widget.Button bLow, String activeMode) {
        int activeBg = 0xFF1B5E20;
        int inactiveBg = 0xFFECEFF1;
        int activeFg = 0xFFFFFFFF;
        int inactiveFg = 0xFF263238;

        if (bAll != null) {
            boolean act = "ALL".equals(activeMode);
            bAll.setBackgroundColor(act ? activeBg : inactiveBg);
            bAll.setTextColor(act ? activeFg : inactiveFg);
            bAll.setTypeface(null, act ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        if (bIn != null) {
            boolean act = "IN_STOCK".equals(activeMode);
            bIn.setBackgroundColor(act ? activeBg : inactiveBg);
            bIn.setTextColor(act ? activeFg : inactiveFg);
            bIn.setTypeface(null, act ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        if (bLow != null) {
            boolean act = "LOW_STOCK".equals(activeMode);
            bLow.setBackgroundColor(act ? 0xFFB71C1C : inactiveBg);
            bLow.setTextColor(act ? activeFg : inactiveFg);
            bLow.setTypeface(null, act ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }
        refreshShopSummaryBanner();
    }

    private void attachShopStockFilterBar() {
        if (tabShopContainer == null) return;
        float dens = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout bar = new android.widget.LinearLayout(this);
        bar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setPadding((int) (4 * dens), (int) (4 * dens), (int) (4 * dens), (int) (4 * dens));
        android.widget.LinearLayout.LayoutParams lpBar = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        lpBar.setMargins((int) (10 * dens), (int) (6 * dens), (int) (10 * dens), (int) (2 * dens));
        bar.setLayoutParams(lpBar);

        android.widget.Button btnAll = new android.widget.Button(this);
        btnAll.setText("Tous");
        btnAll.setTextSize(11.5f);
        btnAll.setAllCaps(false);
        btnAll.setSingleLine(true);

        android.widget.Button btnIn = new android.widget.Button(this);
        btnIn.setText("En stock");
        btnIn.setTextSize(11.5f);
        btnIn.setAllCaps(false);
        btnIn.setSingleLine(true);

        android.widget.Button btnLow = new android.widget.Button(this);
        btnLow.setText("Stock bas");
        btnLow.setTextSize(11.5f);
        btnLow.setAllCaps(false);
        btnLow.setSingleLine(true);

        android.widget.LinearLayout.LayoutParams lpBtn = new android.widget.LinearLayout.LayoutParams(
                0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        int gap = (int) (3 * dens);
        lpBtn.setMargins(gap, 0, gap, 0);
        int padH = (int) (6 * dens);
        int padV = (int) (6 * dens);
        btnAll.setLayoutParams(lpBtn);
        btnIn.setLayoutParams(lpBtn);
        btnLow.setLayoutParams(lpBtn);
        btnAll.setPadding(padH, padV, padH, padV);
        btnIn.setPadding(padH, padV, padH, padV);
        btnLow.setPadding(padH, padV, padH, padV);

        btnAll.setOnClickListener(v -> {
            bizStockFilterMode = "ALL";
            styleFilterButtons(btnAll, btnIn, btnLow, bizStockFilterMode);
            loadProducts();
            Toast.makeText(this, "Filtre : Tous les produits", Toast.LENGTH_SHORT).show();
        });
        btnIn.setOnClickListener(v -> {
            bizStockFilterMode = "IN_STOCK";
            styleFilterButtons(btnAll, btnIn, btnLow, bizStockFilterMode);
            loadProducts();
            Toast.makeText(this, "Filtre : En stock", Toast.LENGTH_SHORT).show();
        });
        btnLow.setOnClickListener(v -> {
            bizStockFilterMode = "LOW_STOCK";
            styleFilterButtons(btnAll, btnIn, btnLow, bizStockFilterMode);
            loadProducts();
            Toast.makeText(this, "Filtre : Stock bas / Rupture", Toast.LENGTH_SHORT).show();
        });

        bar.addView(btnAll);
        bar.addView(btnIn);
        bar.addView(btnLow);

        android.widget.Button btnMargin = new android.widget.Button(this);
        btnMargin.setText("Marge %");
        btnMargin.setTextSize(11.5f);
        btnMargin.setAllCaps(false);
        btnMargin.setSingleLine(true);
        btnMargin.setBackgroundColor(0xFF0D47A1);
        btnMargin.setTextColor(0xFFFFFFFF);
        btnMargin.setTypeface(null, android.graphics.Typeface.BOLD);
        btnMargin.setLayoutParams(lpBtn);
        btnMargin.setPadding(padH, padV, padH, padV);
        btnMargin.setOnClickListener(v -> {
            android.content.SharedPreferences spM = getSharedPreferences("bizniger_sales_prefs", MODE_PRIVATE);
            int curM = spM.getInt("profit_margin_pct", 25);
            final android.widget.EditText etM = new android.widget.EditText(this);
            etM.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            etM.setText(String.valueOf(curM));
            etM.setHint("Pourcentage (ex: 25)");
            new AlertDialog.Builder(this)
                    .setTitle("Marge bénéficiaire estimée (%)")
                    .setView(etM)
                    .setPositiveButton("Enregistrer", (dlgM, w) -> {
                        String raw = etM.getText().toString().trim();
                        if (!raw.isEmpty()) {
                            try {
                                int val = Integer.parseInt(raw);
                                if (val < 0) val = 0;
                                if (val > 100) val = 100;
                                spM.edit().putInt("profit_margin_pct", val).apply();
                                refreshShopSummaryBanner();
                                Toast.makeText(this, "Marge réglée à " + val + "%", Toast.LENGTH_SHORT).show();
                            } catch (Exception ignored) {}
                        }
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        });
        bar.addView(btnMargin);

        bizSummaryBanner = new android.widget.TextView(this);
        bizSummaryBanner.setTextSize(12f);
        bizSummaryBanner.setTextColor(0xFF1B5E20);
        bizSummaryBanner.setBackgroundColor(0xFFE8F5E9);
        bizSummaryBanner.setPadding((int) (10 * dens), (int) (6 * dens), (int) (10 * dens), (int) (6 * dens));
        android.widget.LinearLayout.LayoutParams lpBan = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        lpBan.setMargins((int) (10 * dens), (int) (2 * dens), (int) (10 * dens), (int) (6 * dens));
        bizSummaryBanner.setLayoutParams(lpBan);

        styleFilterButtons(btnAll, btnIn, btnLow, bizStockFilterMode);

        int insertIdx = Math.min(2, tabShopContainer.getChildCount());
        tabShopContainer.addView(bar, insertIdx);
        tabShopContainer.addView(bizSummaryBanner, Math.min(insertIdx + 1, tabShopContainer.getChildCount()));

        android.widget.Button btnResetFilters = new android.widget.Button(this);
        btnResetFilters.setText("Réinitialiser tous les filtres");
        btnResetFilters.setTextSize(12f);
        btnResetFilters.setAllCaps(false);
        btnResetFilters.setSingleLine(true);
        btnResetFilters.setBackgroundColor(0xFF37474F);
        btnResetFilters.setTextColor(0xFFFFFFFF);
        btnResetFilters.setTypeface(null, android.graphics.Typeface.BOLD);
        btnResetFilters.setPadding((int) (10 * dens), (int) (6 * dens), (int) (10 * dens), (int) (6 * dens));
        android.widget.LinearLayout.LayoutParams lpReset = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        lpReset.setMargins((int) (10 * dens), (int) (2 * dens), (int) (10 * dens), (int) (6 * dens));
        btnResetFilters.setLayoutParams(lpReset);
        btnResetFilters.setOnClickListener(v -> {
            if (etSearchProduct != null) etSearchProduct.setText("");
            if (spinnerProdCat != null && spinnerProdCat.getAdapter() != null && spinnerProdCat.getAdapter().getCount() > 0) {
                spinnerProdCat.setSelection(0);
            }
            if (spinnerProdCity != null && spinnerProdCity.getAdapter() != null && spinnerProdCity.getAdapter().getCount() > 0) {
                spinnerProdCity.setSelection(0);
            }
            bizStockFilterMode = "ALL";
            styleFilterButtons(btnAll, btnIn, btnLow, bizStockFilterMode);
            loadProducts();
            Toast.makeText(this, "Tous les filtres ont été réinitialisés", Toast.LENGTH_SHORT).show();
        });
        tabShopContainer.addView(btnResetFilters, Math.min(insertIdx + 2, tabShopContainer.getChildCount()));
    }

    private void loadProducts() {
        String q = etSearchProduct.getText().toString();
        String cat = spinnerProdCat.getSelectedItem() != null ? spinnerProdCat.getSelectedItem().toString() : "Tous les produits";
        String city = spinnerProdCity.getSelectedItem() != null ? spinnerProdCity.getSelectedItem().toString() : "Toutes les villes";
        try {
            ArrayList localProds = new ArrayList(db.getFilteredProducts(q, cat, city));
            productsData = new ArrayList<>(localProds != null ? localProds : new ArrayList<>());
        } catch (Exception e) {
            productsData = new ArrayList<>();
        }
        applyStockFilterToProductsData();
        productAdapter.notifyDataSetChanged();
        final String pq = q.trim().toLowerCase();
        final String pcat = cat;
        final String pcity = city;
        CloudSyncHelper.fetchItems("produits", new CloudSyncHelper.DataCallback() {
            @Override
            public void onSuccess(java.util.List<org.json.JSONObject> items) {
                final ArrayList remoteList = new ArrayList();
                for (org.json.JSONObject obj : items) {
                    String nm = obj.optString("name", "");
                    String c = obj.optString("category", "");
                    String ci = obj.optString("city", "");
                    Object rawPrice = obj.opt("price"); String pr = (rawPrice == null || rawPrice == org.json.JSONObject.NULL) ? "0" : String.valueOf(rawPrice);
                    String de = obj.optString("description", "");
                    String sn = obj.optString("shopName", "");
                    String ph = obj.optString("phone", "");
                    String photo = obj.optString("photoUri", "");
                    String uid = String.valueOf(obj.optInt("userId", -1));
                    String cid = obj.optString("cloudId", String.valueOf(System.currentTimeMillis()));
                    if (!pcat.equals("Tous les produits") && !c.equalsIgnoreCase(pcat)) continue;
                    if (!pcity.equals("Toutes les villes") && !ci.equalsIgnoreCase(pcity)) continue;
                    if (!pq.isEmpty() && !(nm.toLowerCase().contains(pq) || de.toLowerCase().contains(pq) || sn.toLowerCase().contains(pq))) continue;
                    java.util.Map m = new java.util.HashMap();
                    m.put("id", String.valueOf(Math.abs(cid.hashCode())));
                    m.put("user_id", uid);
                    m.put("shop_name", sn);
                    m.put("phone", ph);
                    m.put("seller_phone", ph);
                    m.put("city", ci);
                    m.put("category", c);
                    m.put("name", nm);
                    m.put("price", pr);
                    m.put("photo_uri", photo);
                    m.put("description", de);
                    remoteList.add(m);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        java.util.Set existingKeys = new java.util.HashSet();
                        for (Map existing : productsData) {
                            existingKeys.add(String.valueOf(existing.get("name")) + "|" + String.valueOf(existing.get("phone")));
                        }
                        try {
                            for (Object o : remoteList) {
                                Map<String, String> rm = (Map<String, String>) o;
                                String rk = String.valueOf(rm.get("name")) + "|" + String.valueOf(rm.get("phone"));
                                if (!existingKeys.contains(rk)) {
                                    productsData.add(rm);
                                    existingKeys.add(rk);
                                }
                            }
                            applyStockFilterToProductsData();
                            productAdapter.notifyDataSetChanged();
                        } catch (Exception ignored) {}
                    }
                });
            }
            @Override
            public void onError(String errorMessage) {}
        });

    }
    private void loadCloudShops() {
        CloudSyncHelper.fetchItems("boutiques", new CloudSyncHelper.DataCallback() {
            @Override
            public void onSuccess(java.util.List<org.json.JSONObject> items) {
                if (items == null || items.isEmpty()) return;
                final java.util.ArrayList<java.util.Map<String, String>> remoteShops = new java.util.ArrayList<>();
                for (org.json.JSONObject obj : items) {
                    if (obj == null) continue;
                    String sName = obj.optString("name", "").trim();
                    if (sName.isEmpty()) continue;
                    String sDesc = obj.optString("description", "");
                    String sCity = obj.optString("city", "");
                    String sPhone = obj.optString("phone", "");
                    String ownerName = obj.optString("ownerName", "Boutique");
                    int ownerId = obj.optInt("ownerId", -1);
                    String cid = obj.optString("cloudId", sName);

                    java.util.Map<String, String> m = new java.util.HashMap<>();
                    m.put("id", String.valueOf(Math.abs(cid.hashCode())));
                    m.put("user_id", String.valueOf(ownerId));
                    m.put("shop_name", sName);
                    m.put("name", sName + " (Boutique)");
                    m.put("category", "Boutique");
                    m.put("price", "0 FCFA");
                    m.put("city", sCity);
                    m.put("phone", sPhone);
                    m.put("seller_phone", sPhone);
                    m.put("owner_name", ownerName);
                    m.put("description", (sDesc.isEmpty() ? "Boutique partagée" : sDesc) + (ownerName.isEmpty() ? "" : " — Gérant : " + ownerName));
                    m.put("photo_uri", "");
                    m.put("item_type", "Boutique");
                    remoteShops.add(m);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if (productsData == null || productAdapter == null) return;
                            java.util.Set<String> seen = new java.util.HashSet<>();
                            for (Map<String, String> existing : productsData) {
                                seen.add(String.valueOf(existing.get("name")) + "|" + String.valueOf(existing.get("phone")));
                            }
                            boolean added = false;
                            for (java.util.Map<String, String> sm : remoteShops) {
                                String key = String.valueOf(sm.get("name")) + "|" + String.valueOf(sm.get("phone"));
                                if (!seen.contains(key)) {
                                    productsData.add(sm);
                                    seen.add(key);
                                    added = true;
                                }
                            }
                            if (added) {
                                applyStockFilterToProductsData();
                                productAdapter.notifyDataSetChanged();
                            }
                        } catch (Exception ignored) {}
                    }
                });
            }

            @Override
            public void onError(String errorMessage) {}
        });
    }

    private boolean hasActiveShopSubscriptionOrPrompt() {
        try {
            if (db == null || currentUserId == -1) return true;
            java.util.Map<String, Object> st = db.getShopSubscriptionStatus(currentUserId);
            boolean isActive = Boolean.TRUE.equals(st.get("is_active"));
            boolean isPremium = Boolean.TRUE.equals(st.get("is_premium"));
            int daysLeft = st.get("days_left") instanceof Integer ? (Integer) st.get("days_left") : 0;
            if (isActive) {
                return true;
            }
            android.widget.Toast.makeText(this, "Abonnement expiré : activez Premium pour publier.", android.widget.Toast.LENGTH_LONG).show();
            showUpgradePremiumDialog(currentUserId, daysLeft, isPremium);
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    private void publishNewService() {
        if (!hasActiveShopSubscriptionOrPrompt()) return;

        String title = etNewSvcTitle.getText().toString().trim();
        String cat = spinnerNewSvcCat.getSelectedItem().toString();
        String priceStr = etNewSvcPrice.getText().toString().trim();
        String desc = etNewSvcDesc.getText().toString().trim();

        if (currentUser == null) {
            Toast.makeText(this, "Session utilisateur introuvable", Toast.LENGTH_SHORT).show();
            return;
        }
        if (title.isEmpty()) {
            etNewSvcTitle.requestFocus();
            Toast.makeText(this, "Entrez le titre de la prestation", Toast.LENGTH_SHORT).show();
            return;
        }
        if (desc.isEmpty()) {
            etNewSvcDesc.requestFocus();
            Toast.makeText(this, "Entrez une description de la prestation", Toast.LENGTH_SHORT).show();
            return;
        }
        int price = 0;
        try {
            price = Integer.parseInt(priceStr);
        } catch (Exception e) {
            etNewSvcPrice.requestFocus();
            Toast.makeText(this, "Prix invalide", Toast.LENGTH_SHORT).show();
            return;
        }
        if (price <= 0) {
            etNewSvcPrice.requestFocus();
            Toast.makeText(this, "Le prix doit être supérieur à 0 FCFA", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean ok = db.addService(
                currentUserId,
                currentUser.get("name"),
                currentUser.get("phone"),
                currentUser.get("city"),
                cat, title, price, desc
        );
        if (ok) {
            try {
                org.json.JSONObject sj = new org.json.JSONObject();
                sj.put("userId", currentUserId);
                sj.put("ownerName", currentUser.get("name") != null ? currentUser.get("name") : "");
                sj.put("phone", currentUser.get("phone") != null ? currentUser.get("phone") : "");
                sj.put("city", currentUser.get("city") != null ? currentUser.get("city") : "");
                sj.put("title", etNewSvcTitle.getText().toString().trim());
                sj.put("category", spinnerNewSvcCat.getSelectedItem().toString());
                sj.put("price", etNewSvcPrice.getText().toString().trim());
                sj.put("description", etNewSvcDesc.getText().toString().trim());
                sj.put("timestamp", System.currentTimeMillis());
                CloudSyncHelper.pushItem("services", etNewSvcTitle.getText().toString().trim() + "_" + System.currentTimeMillis(), sj, null);
            } catch (Exception ignored) {
            }
        }
        if (ok) {
            etNewSvcTitle.setText("");
            etNewSvcPrice.setText("");
            etNewSvcDesc.setText("");
            Toast.makeText(this, "Prestation publiée !", Toast.LENGTH_SHORT).show();
            selectTab(0);
        }

    }
    private void saveUserShop() {
        String shopName = etShopName.getText().toString().trim().replaceAll("\s+".replace("\\\\", "\\"), " ");
        String shopDesc = etShopDesc.getText().toString().trim().replaceAll("\s+".replace("\\\\", "\\"), " ");
        if (currentUser == null || currentUserId == -1) {
            Toast.makeText(this, "Session utilisateur introuvable", Toast.LENGTH_SHORT).show();
            return;
        }
        if (shopName.length() < 2) {
            Toast.makeText(this, "Entrez un nom de boutique (2 caractères minimum)", Toast.LENGTH_SHORT).show();
            return;
        }
        if (shopName.length() > 80) {
            shopName = shopName.substring(0, 80).trim();
        }
        if (shopDesc.length() > 300) {
            shopDesc = shopDesc.substring(0, 300).trim();
        }
        String city = currentUser.get("city") != null ? currentUser.get("city") : "";
        String phone = currentUser.get("phone") != null ? currentUser.get("phone") : "";
        db.saveOrUpdateShop(currentUserId, shopName, shopDesc, city, phone);
        try {
            String ownerName = currentUser.get("name") != null ? currentUser.get("name") : "";
            String shopKey = currentUserId + "_" + shopName.toLowerCase().replaceAll("[^a-z0-9]+", "_");
            org.json.JSONObject shopJson = new org.json.JSONObject();
            shopJson.put("ownerId", currentUserId);
            shopJson.put("ownerName", ownerName);
            shopJson.put("name", shopName);
            shopJson.put("description", shopDesc);
            shopJson.put("city", city);
            shopJson.put("phone", phone);
            shopJson.put("updatedAt", System.currentTimeMillis());
            CloudSyncHelper.pushItem("boutiques", shopKey, shopJson, null);
        } catch (Exception ignored) {}
        Toast.makeText(this, "Boutique enregistrée !", Toast.LENGTH_SHORT).show();
    }
    private void publishNewProduct() {
        if (!hasActiveShopSubscriptionOrPrompt()) return;

        String name = etNewProdName.getText().toString().trim();
        String cat = spinnerNewProdCat.getSelectedItem().toString();
        String priceStr = etNewProdPrice.getText().toString().trim();
        String desc = etNewProdDesc.getText().toString().trim();

        if (name.isEmpty() || priceStr.isEmpty() || currentUser == null) {
            Toast.makeText(this, "Entrez le nom et le prix du produit", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, String> shop = db.getShopByUserId(currentUserId);
        String shopName = shop != null ? shop.get("shop_name") : ("Boutique de " + currentUser.get("name"));
        if (shop == null) {
            db.saveOrUpdateShop(currentUserId, shopName, desc, currentUser.get("city"), currentUser.get("phone"));
            }

        int price = Integer.parseInt(priceStr);
        boolean ok = db.addProduct(
                currentUserId, shopName, currentUser.get("phone"),
                currentUser.get("city"), cat, name, price, selectedProductPhotoUri, desc
        );
        if (ok) {
            try {
                org.json.JSONObject pj = new org.json.JSONObject();
                pj.put("userId", currentUserId);
                pj.put("shopName", shopName);
                pj.put("phone", currentUser.get("phone") != null ? currentUser.get("phone") : "");
                pj.put("city", currentUser.get("city") != null ? currentUser.get("city") : "");
                pj.put("category", cat);
                pj.put("name", name);
                pj.put("price", price);
                pj.put("photoUri", selectedProductPhotoUri != null ? selectedProductPhotoUri : "");
                pj.put("description", desc);
                pj.put("timestamp", System.currentTimeMillis());
                CloudSyncHelper.pushItem("produits", name + "_" + System.currentTimeMillis(), pj, null);
            } catch (Exception ignored) {
            }
            etNewProdName.setText("");
            etNewProdPrice.setText("");
            etNewProdDesc.setText("");
            selectedProductPhotoUri = "";
            ivNewProdPhoto.setImageResource(R.drawable.app_logo);
            Toast.makeText(this, "Produit ajouté à votre boutique !", Toast.LENGTH_SHORT).show();
            selectTab(1);
        }

    }
    private void openRequestDialog(final int targetUserId, final String itemType, final String itemTitle) {
        final EditText etMsg = new EditText(this);
        etMsg.setHint("Votre besoin, quantité ou message...");

        new AlertDialog.Builder(this)
                .setTitle("Solliciter : " + itemTitle)
                .setView(etMsg)
                .setPositiveButton("Envoyer", (d, w) -> {
                    String msg = etMsg.getText().toString().trim();
                    if (msg.isEmpty()) msg = "Je souhaite vous contacter au sujet de : " + itemTitle;
                    String senderName = currentUser != null ? currentUser.get("name") : "Membre";
                    String senderPhone = currentUser != null ? currentUser.get("phone") : "";
                    db.addRequest(targetUserId, senderName, senderPhone, itemType, itemTitle, msg);
                    Toast.makeText(this, "Demande envoyée !", Toast.LENGTH_SHORT).show();
                    if ("Commande Boutique".equals(itemType)) {
                        long unitPrice = 0L;
                        String matchedKey = null;
                        for (Map<String, String> prod : productsData) {
                            String pName = prod.get("name");
                            if (pName != null && pName.equals(itemTitle)) {
                                String rawP = prod.get("price");
                                if (rawP != null) {
                                    String digits = rawP.replaceAll("[^0-9]", "");
                                    if (!digits.isEmpty()) {
                                        try { unitPrice = Long.parseLong(digits); } catch (Exception ignored) {}
                                    }
                                }
                                String rawId = prod.get("id");
                                String pPhone = prod.get("seller_phone");
                                if (pPhone == null || pPhone.isEmpty()) pPhone = prod.get("phone");
                                if (pPhone == null) pPhone = "";
                                matchedKey = "stock_" + ((rawId != null && !rawId.trim().isEmpty()) ? rawId.trim() : (pName + "_" + pPhone));
                                break;
                            }
                        }
                        android.content.SharedPreferences spSales = getSharedPreferences("bizniger_sales_prefs", MODE_PRIVATE);
                        long prevCa = spSales.getLong("total_ca", 0L);
                        int prevCount = spSales.getInt("order_count", 0);
                        spSales.edit()
                                .putLong("total_ca", prevCa + unitPrice)
                                .putInt("order_count", prevCount + 1)
                                .apply();
                        if (matchedKey != null) {
                            android.content.SharedPreferences spSt = getSharedPreferences("bizniger_stock_prefs", MODE_PRIVATE);
                            int curSt = spSt.getInt(matchedKey, 5);
                            int nextSt = Math.max(0, curSt - 1);
                            spSt.edit().putInt(matchedKey, nextSt).apply();
                        }
                        if (productAdapter != null) productAdapter.notifyDataSetChanged();
                    }
                        String orderRef = generateOrderReference();
                        String confirmCode = generateConfirmationCode();
                        String cityVal = (bizSelectedCity != null && !"Toutes les villes".equals(bizSelectedCity)) ? bizSelectedCity : "Niamey";
                        showOrderReceiptDialog(orderRef, confirmCode, itemTitle, itemType, msg, "", cityVal, "Membre #" + targetUserId);
                })
                .setNegativeButton("Annuler", null)
                .show();

    }
    private void openWhatsapp(String phone, String text) {
        String clean = phone.replaceAll("[^0-9]", "");
        if (!clean.startsWith("227") && clean.length() == 8) clean = "227" + clean;
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + clean + "?text=" + Uri.encode(text))));

    }
    private void openDetail(String badge, String title, String price, String owner, String desc, String photoUri, int targetUserId, String itemType) {
        try {
            Intent i = new Intent(this, DetailActivity.class);
            i.putExtra("badge", badge != null ? badge : "");
            i.putExtra("title", title != null ? title : "Produit");
            i.putExtra("price", price != null ? price : "0 FCFA");
            i.putExtra("owner", owner != null ? owner : "");
            i.putExtra("desc", desc != null ? desc : "");
            String safePhoto = (photoUri != null && !photoUri.startsWith("content://")) ? photoUri : "";
            i.putExtra("photo_uri", safePhoto);
            i.putExtra("target_user_id", targetUserId);
            i.putExtra("item_type", itemType != null ? itemType : "Commande Boutique");
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Impossible d'ouvrir les détails", Toast.LENGTH_SHORT).show();
        }

    }
    private class ServiceAdapter extends BaseAdapter {
        @Override
        public int getCount() { return servicesData.size(); }

        @Override
        public Object getItem(int position) { return servicesData.get(position); }

        @Override
        public long getItemId(int position) { return Long.parseLong(servicesData.get(position).get("id")); }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_service, parent, false);
            }
            Map<String, String> item = servicesData.get(position);
            String title = item.get("title");
            String phone = item.get("provider_phone");
            int ownerId = Integer.parseInt(item.get("user_id"));

            ((TextView) convertView.findViewById(R.id.tvSvcCategory)).setText(item.get("category"));
            ((TextView) convertView.findViewById(R.id.tvSvcPrice)).setText(item.get("price") + " FCFA");
            ((TextView) convertView.findViewById(R.id.tvSvcTitle)).setText(title);
            ((TextView) convertView.findViewById(R.id.tvSvcProvider)).setText((item.get("provider_name") == null || item.get("provider_name").trim().isEmpty() || "null".equalsIgnoreCase(item.get("provider_name").trim()) ? "Prestataire BizNiger" : item.get("provider_name").trim()) + " - " + item.get("city"));
            ((TextView) convertView.findViewById(R.id.tvSvcDesc)).setText(item.get("description"));

            convertView.findViewById(R.id.btnSvcSollicit).setOnClickListener(v -> openRequestDialog(ownerId, "Prestation", title));
            convertView.findViewById(R.id.btnSvcCall).setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone))));
            convertView.findViewById(R.id.btnSvcWhatsapp).setOnClickListener(v -> openWhatsapp(phone, "Bonjour, je vous sollicite pour : " + title + " sur BizNiger."));

            convertView.setOnClickListener(v -> openDetail(
                    item.get("category"), title, item.get("price") + " FCFA",
                    (item.get("provider_name") == null || item.get("provider_name").trim().isEmpty() || "null".equalsIgnoreCase(item.get("provider_name").trim()) ? "Prestataire BizNiger" : item.get("provider_name").trim()) + " - " + item.get("city") + ((phone == null || phone.trim().isEmpty() || "null".equalsIgnoreCase(phone.trim())) ? " - Tél: Non renseigné" : " - Tél: " + phone.trim()),
                    item.get("description"), "", ownerId, "Prestation"
            ));
            return convertView;
        }

    }


    private class ProductAdapter extends BaseAdapter {
        @Override
        public int getCount() { return productsData.size(); }

        @Override
        public Object getItem(int position) { return productsData.get(position); }

        @Override
        public long getItemId(int position) {
            try {
                String rawId = productsData.get(position).get("id");
                return rawId != null ? Long.parseLong(rawId) : position;
            } catch (Exception e) {
                return position;
            }
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_product, parent, false);
            }
            Map<String, String> item = productsData.get(position);
            String name = item.get("name");
            String rawPhone = item.get("seller_phone");
            if (rawPhone == null || rawPhone.isEmpty()) rawPhone = item.get("phone");
            if (rawPhone == null) rawPhone = "";
            final String phone = rawPhone;
            final String photo = item.get("photo_uri");
            int parsedOwnerId = -1;
            try {
                String rawUid = item.get("user_id");
                if (rawUid != null && !rawUid.isEmpty()) parsedOwnerId = Integer.parseInt(rawUid);
            } catch (Exception ignored) {}
            final int ownerId = parsedOwnerId;

            ImageView thumb = convertView.findViewById(R.id.ivProdThumb);
            thumb.setImageResource(R.drawable.app_logo);
            if (photo != null && !photo.isEmpty() && !photo.startsWith("content://")) {
                try {
                    thumb.setImageURI(Uri.parse(photo));
                } catch (Exception ignored) {
                    thumb.setImageResource(R.drawable.app_logo);
                }
            }

            ((TextView) convertView.findViewById(R.id.tvProdShopBadge)).setText(item.get("shop_name") + " - " + item.get("city"));
            ((TextView) convertView.findViewById(R.id.tvProdName)).setText(name);
            ((TextView) convertView.findViewById(R.id.tvProdPrice)).setText(item.get("price") + " FCFA");

            int stQty = getStoredProductStock(item);
            android.widget.TextView tvBadge = convertView.findViewWithTag("biz_stock_badge_tv");
            if (tvBadge == null && convertView instanceof android.view.ViewGroup) {
                float dBadge = getResources().getDisplayMetrics().density;
                tvBadge = new android.widget.TextView(MainActivity.this);
                tvBadge.setTag("biz_stock_badge_tv");
                tvBadge.setTextSize(11.5f);
                tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);
                tvBadge.setPadding((int) (8 * dBadge), (int) (4 * dBadge), (int) (8 * dBadge), (int) (4 * dBadge));
                android.widget.LinearLayout.LayoutParams lpBadge = new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
                lpBadge.setMargins((int) (8 * dBadge), (int) (4 * dBadge), (int) (8 * dBadge), (int) (4 * dBadge));
                tvBadge.setLayoutParams(lpBadge);
                ((android.view.ViewGroup) convertView).addView(tvBadge, Math.min(2, ((android.view.ViewGroup) convertView).getChildCount()));
            }
            if (tvBadge != null) {
                if (stQty <= 0) {
                    tvBadge.setText("Rupture • Stock: 0 (Appui long = modifier)");
                    tvBadge.setBackgroundColor(0xFFFFEBEE);
                    tvBadge.setTextColor(0xFFB71C1C);
                } else if (stQty <= 2) {
                    tvBadge.setText("Stock bas • Stock: " + stQty + " (Appui long = modifier)");
                    tvBadge.setBackgroundColor(0xFFFFF8E1);
                    tvBadge.setTextColor(0xFFE65100);
                } else {
                    tvBadge.setText("En stock • Stock: " + stQty + " (Appui long = modifier)");
                    tvBadge.setBackgroundColor(0xFFE8F5E9);
                    tvBadge.setTextColor(0xFF1B5E20);
                }
            }

            convertView.findViewById(R.id.btnProdOrder).setOnClickListener(v -> openRequestDialog(ownerId, "Commande Boutique", name));
            convertView.findViewById(R.id.btnProdWhatsapp).setOnClickListener(v -> openWhatsapp(phone, "Bonjour, je souhaite commander : " + name + " (" + item.get("price") + " FCFA) sur BizNiger."));

            final String shopBadge = (item.get("shop_name") != null ? item.get("shop_name") : "Boutique") + " - " + (item.get("category") != null ? item.get("category") : "");
            final String prodPrice = (item.get("price") != null ? item.get("price") : "0") + " FCFA";
            final String ownerInfo = "Boutique : " + (item.get("shop_name") != null ? item.get("shop_name") : "")
                    + " - " + (item.get("city") != null ? item.get("city") : "")
                    + ((phone == null || phone.trim().isEmpty() || "null".equalsIgnoreCase(phone.trim())) ? " - Tél: Non renseigné" : " - Tél: " + phone.trim());
            final String prodDesc = item.get("description") != null ? item.get("description") : "";
            convertView.setOnClickListener(v -> openDetail(
                    shopBadge, name, prodPrice, ownerInfo, prodDesc, photo, ownerId, "Commande Boutique"
            ));
            convertView.setOnLongClickListener(v -> {
                showEditProductStockDialog(item);
                return true;
            });
            return convertView;
    }

    }
    private static class SimpleWatcher implements TextWatcher {
        private final Runnable action;
        SimpleWatcher(Runnable action) { this.action = action; }
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) { action.run(); }
        @Override public void afterTextChanged(Editable s) {}
    }
    private void applyFeaturedShopsBadgeAndOrder() {
        try {
            java.lang.reflect.Field fList = null;
            for (java.lang.reflect.Field fld : this.getClass().getDeclaredFields()) {
                if (android.widget.ListView.class.isAssignableFrom(fld.getType())) {
                    String n = fld.getName().toLowerCase(java.util.Locale.ROOT);
                    if (n.contains("shop") || n.contains("boutique")) {
                        fList = fld;
                        break;
                    }
                }
            }
            if (fList == null) return;
            fList.setAccessible(true);
            Object lvObj = fList.get(this);
            if (!(lvObj instanceof android.widget.ListView)) return;
            android.widget.ListView shopLv = (android.widget.ListView) lvObj;

            DatabaseHelper localDb = new DatabaseHelper(MainActivity.this);
            java.util.List<java.util.Map<String, String>> sortedShops = localDb.getShopsSortedFeaturedFirst();
            if (sortedShops == null || sortedShops.isEmpty()) return;

            java.util.List<String> labels = new java.util.ArrayList<>();
            for (java.util.Map<String, String> s : sortedShops) {
                String name = s.get("shop_name");
                if (name == null || name.trim().isEmpty()) name = s.get("name");
                if (name == null) name = "Boutique";
                String city = s.get("city") != null ? s.get("city").trim() : "";
                String featPrefix = "1".equals(s.get("_featured")) ? "★ À LA UNE • " : "";
                String ratingPart = (s.get("_rating_label") != null && !s.get("_rating_label").isEmpty())
                        ? " | " + s.get("_rating_label")
                        : "";
                String cityPart = !city.isEmpty() ? " (" + city + ")" : "";
                labels.add(featPrefix + name.trim() + cityPart + ratingPart);
            }
            shopLv.setAdapter(new android.widget.ArrayAdapter<>(MainActivity.this, android.R.layout.simple_list_item_1, labels));
        } catch (Exception ignored) {}
    }

    private java.util.List<String> bizCachedAllItems = new java.util.ArrayList<>();
    private String bizSelectedCity = "Toutes les villes";
    private String bizSearchQuery = "";

    private void setupSearchAndCityFilter() {
        try {
            android.view.View rootView = findViewById(android.R.id.content);
            if (!(rootView instanceof android.view.ViewGroup)) return;
            android.view.ViewGroup contentGroup = (android.view.ViewGroup) rootView;
            if (contentGroup.getChildCount() == 0) return;

            android.view.View firstChild = contentGroup.getChildAt(0);
            android.view.ViewGroup targetContainer = null;
            if (firstChild instanceof android.widget.LinearLayout) {
                targetContainer = (android.widget.LinearLayout) firstChild;
            } else if (firstChild instanceof android.widget.ScrollView) {
                android.widget.ScrollView sv = (android.widget.ScrollView) firstChild;
                if (sv.getChildCount() > 0 && sv.getChildAt(0) instanceof android.widget.LinearLayout) {
                    targetContainer = (android.widget.LinearLayout) sv.getChildAt(0);
                }
            }
            if (targetContainer == null) return;

            // Capturer les libelles existants dans la premiere ListView trouvee
            android.widget.ListView mainLv = null;
            for (java.lang.reflect.Field fld : this.getClass().getDeclaredFields()) {
                if (android.widget.ListView.class.isAssignableFrom(fld.getType())) {
                    fld.setAccessible(true);
                    Object obj = fld.get(this);
                    if (obj instanceof android.widget.ListView) {
                        mainLv = (android.widget.ListView) obj;
                        if (mainLv.getAdapter() != null && mainLv.getAdapter().getCount() > 0) {
                            break;
                        }
                    }
                }
            }
            if (mainLv != null && mainLv.getAdapter() != null) {
                bizCachedAllItems.clear();
                android.widget.ListAdapter ad = mainLv.getAdapter();
                for (int i = 0; i < ad.getCount(); i++) {
                    Object item = ad.getItem(i);
                    if (item != null) bizCachedAllItems.add(item.toString());
                }
            }

            android.widget.LinearLayout bar = new android.widget.LinearLayout(MainActivity.this);
            bar.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            bar.setPadding(16, 12, 16, 8);
            bar.setBackgroundColor(0xFFF1F8E9);

            final android.widget.EditText etSearch = new android.widget.EditText(MainActivity.this);
            etSearch.setHint("Rechercher...");
            etSearch.setSingleLine(true);
            etSearch.setTextSize(14f);
            android.widget.LinearLayout.LayoutParams lpSearch = new android.widget.LinearLayout.LayoutParams(
                    0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f);
            lpSearch.rightMargin = 8;
            etSearch.setLayoutParams(lpSearch);

            final String[] cities = new String[]{"Toutes les villes", "Niamey", "Maradi", "Zinder", "Tahoua", "Agadez", "Diffa", "Dosso", "Tillabéri"};
            final android.widget.Spinner spCity = new android.widget.Spinner(MainActivity.this);
            android.widget.ArrayAdapter<String> cityAdapter = new android.widget.ArrayAdapter<String>(
                    MainActivity.this, android.R.layout.simple_spinner_dropdown_item, cities);
            spCity.setAdapter(cityAdapter);
            android.widget.LinearLayout.LayoutParams lpCity = new android.widget.LinearLayout.LayoutParams(
                    0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            spCity.setLayoutParams(lpCity);

            bar.setTag("biz_injected_search_bar");
            android.view.View existingBar = targetContainer.findViewWithTag("biz_injected_search_bar");
            if (existingBar != null) { targetContainer.removeView(existingBar); }
            if (true) return;
            bar.addView(etSearch);
            bar.addView(spCity);
            targetContainer.addView(bar, 0);

            final android.widget.ListView targetListView = mainLv;
            etSearch.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    bizSearchQuery = s != null ? s.toString().trim().toLowerCase(java.util.Locale.ROOT) : "";
                    applySearchAndCityFilter(targetListView);
                }

                @Override
                public void afterTextChanged(android.text.Editable s) {}
            });

            spCity.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
                    bizSelectedCity = cities[position];
                    applySearchAndCityFilter(targetListView);
                }

                @Override
                public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
        } catch (Exception ignored) {}
    }

    private void applySearchAndCityFilter(android.widget.ListView lv) {
        try {
            if (lv == null || bizCachedAllItems.isEmpty()) return;
            java.util.List<String> filtered = new java.util.ArrayList<>();
            boolean filterCity = bizSelectedCity != null && !"Toutes les villes".equals(bizSelectedCity);
            String cityLower = filterCity ? bizSelectedCity.toLowerCase(java.util.Locale.ROOT) : "";

            for (String entry : bizCachedAllItems) {
                String lower = entry.toLowerCase(java.util.Locale.ROOT);
                boolean okQuery = bizSearchQuery.isEmpty() || lower.contains(bizSearchQuery);
                boolean okCity = !filterCity || lower.contains(cityLower);
                if (okQuery && okCity) {
                    filtered.add(entry);
                }
            }
            lv.setAdapter(new android.widget.ArrayAdapter<>(MainActivity.this, android.R.layout.simple_list_item_1, filtered));
        } catch (Exception ignored) {}
    }

    private String formatBizMapEntry(Object obj) {
        if (obj == null) return "";
        if (!(obj instanceof java.util.Map)) {
            String s = obj.toString();
            if (!s.startsWith("{") || !s.endsWith("}")) return s;
        }
        try {
            java.util.Map<?, ?> m = (java.util.Map<?, ?>) obj;
            String title = pickFirstNonEmpty(m, "title", "name", "shop_name", "service_name");
            String cat = pickFirstNonEmpty(m, "category");
            String price = pickFirstNonEmpty(m, "price");
            String city = pickFirstNonEmpty(m, "city");
            String provider = pickFirstNonEmpty(m, "provider_name", "owner_name", "seller_name");
            String desc = pickFirstNonEmpty(m, "description");

            StringBuilder sb = new StringBuilder();
            if (!title.isEmpty()) {
                sb.append(title);
            } else {
                sb.append("Annonce");
            }
            if (!price.isEmpty()) {
                sb.append(" — ").append(price).append(" FCFA");
            }
            if (!city.isEmpty()) {
                sb.append(" (").append(city).append(")");
            }
            if (!cat.isEmpty() || !provider.isEmpty()) {
                sb.append("\n");
                if (!cat.isEmpty()) sb.append(cat);
                if (!cat.isEmpty() && !provider.isEmpty()) sb.append(" • ");
                if (!provider.isEmpty()) sb.append(provider);
            }
            if (!desc.isEmpty()) {
                String shortDesc = desc.length() > 80 ? desc.substring(0, 80) + "..." : desc;
                sb.append("\n").append(shortDesc);
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return obj.toString();
        }
    }

    private String pickFirstNonEmpty(java.util.Map<?, ?> m, String... keys) {
        for (String k : keys) {
            if (m.containsKey(k) && m.get(k) != null) {
                String val = String.valueOf(m.get(k)).trim();
                if (!val.isEmpty() && !"null".equalsIgnoreCase(val)) {
                    return val;
                }
            }
        }
        return "";
    }


    private void sanitizeBizListViews() {
        try {
            for (java.lang.reflect.Field fld : this.getClass().getDeclaredFields()) {
                if (android.widget.ListView.class.isAssignableFrom(fld.getType())) {
                    fld.setAccessible(true);
                    Object o = fld.get(this);
                    if (!(o instanceof android.widget.ListView)) continue;
                    android.widget.ListView lv = (android.widget.ListView) o;
                    android.widget.ListAdapter ad = lv.getAdapter();
                    if (ad == null || ad.getCount() == 0) continue;
                    boolean needsFormat = false;
                    java.util.List<String> cleanItems = new java.util.ArrayList<>();
                    for (int i = 0; i < ad.getCount(); i++) {
                        Object item = ad.getItem(i);
                        String formatted = formatBizMapEntry(item);
                        if (item instanceof java.util.Map || (item != null && item.toString().contains("owner_name="))) {
                            needsFormat = true;
                        }
                        cleanItems.add(formatted);
                    }
                    if (needsFormat) {
                        lv.setAdapter(new android.widget.ArrayAdapter<>(MainActivity.this, android.R.layout.simple_list_item_1, cleanItems));
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private void fixNullProvidersInList(java.util.List<java.util.Map<String, String>> list) {
        if (list == null) return;
        DatabaseHelper localDb = new DatabaseHelper(MainActivity.this);
        java.util.Iterator<java.util.Map<String, String>> it = list.iterator();
        while (it.hasNext()) {
            java.util.Map<String, String> m = it.next();
            if (m == null) continue;
            String idKey = m.get("id") != null ? "srv_" + m.get("id").trim() : "";
            String titleKey = m.get("title") != null ? "title_" + m.get("title").trim().toLowerCase(java.util.Locale.ROOT) : "";
            if ((!idKey.isEmpty() && localDb.isItemLocallyDeleted(idKey))
                    || (!titleKey.isEmpty() && localDb.isItemLocallyDeleted(titleKey))) {
                it.remove();
                continue;
            }
            String prov = m.get("provider_name");
            if (prov == null || prov.trim().isEmpty() || "null".equalsIgnoreCase(prov.trim())) {
                String fb = m.get("owner_name");
                if (fb == null || fb.trim().isEmpty() || "null".equalsIgnoreCase(fb.trim())) {
                    fb = "Prestataire BizNiger";
                }
                m.put("provider_name", fb.trim());
            }
    }

    }
    private void filterDeletedFromViews() {
        try {
            DatabaseHelper localDb = new DatabaseHelper(MainActivity.this);
            for (java.lang.reflect.Field fld : this.getClass().getDeclaredFields()) {
                fld.setAccessible(true);
                Object val = fld.get(this);
                if (val instanceof java.util.List) {
                    java.util.List<?> lst = (java.util.List<?>) val;
                    java.util.Iterator<?> it = lst.iterator();
                    while (it.hasNext()) {
                        Object item = it.next();
                        if (item instanceof java.util.Map) {
                            java.util.Map<?, ?> m = (java.util.Map<?, ?>) item;
                            Object idObj = m.get("id");
                            Object titleObj = m.get("title");
                            String idK = idObj != null ? "srv_" + String.valueOf(idObj).trim() : "";
                            String tiK = titleObj != null ? "title_" + String.valueOf(titleObj).trim().toLowerCase(java.util.Locale.ROOT) : "";
                            if ((!idK.isEmpty() && localDb.isItemLocallyDeleted(idK))
                                    || (!tiK.isEmpty() && localDb.isItemLocallyDeleted(tiK))) {
                                it.remove();
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
    }



    private void scrubDeletedServicesDeep() {
        try {
            DatabaseHelper localDb = new DatabaseHelper(this);
            for (java.lang.reflect.Field fld : this.getClass().getDeclaredFields()) {
                fld.setAccessible(true);
                Object val = fld.get(this);
                if (val instanceof java.util.List) {
                    java.util.List<?> lst = (java.util.List<?>) val;
                    java.util.Iterator<?> it = lst.iterator();
                    while (it.hasNext()) {
                        Object item = it.next();
                        if (item instanceof java.util.Map) {
                            java.util.Map<?, ?> m = (java.util.Map<?, ?>) item;
                            String idStr = m.get("id") != null ? String.valueOf(m.get("id")).trim() : "";
                            String titleStr = m.get("title") != null ? String.valueOf(m.get("title")).trim().toLowerCase(java.util.Locale.ROOT) : "";
                            if ((!idStr.isEmpty() && localDb.isItemLocallyDeleted("srv_" + idStr))
                                    || (!titleStr.isEmpty() && localDb.isItemLocallyDeleted("title_" + titleStr))) {
                                it.remove();
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private boolean isBlockedServiceEntry(String idVal, String titleVal) {
        try {
            DatabaseHelper hDb = new DatabaseHelper(this);
            if (idVal != null && !idVal.trim().isEmpty() && hDb.isItemLocallyDeleted("srv_" + idVal.trim())) {
                return true;
            }
            if (titleVal != null && !titleVal.trim().isEmpty()
                    && hDb.isItemLocallyDeleted("title_" + titleVal.trim().toLowerCase(java.util.Locale.ROOT))) {
                return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private void stripDeletedFromServicesList() {
        try {
            if (servicesData == null) return;
            java.util.Iterator<java.util.Map<String, String>> it = servicesData.iterator();
            while (it.hasNext()) {
                java.util.Map<String, String> row = it.next();
                if (row == null) continue;
                String idV = row.get("id");
                String tiV = row.get("title");
                if (isBlockedServiceEntry(idV, tiV) || (tiV != null && "informaticien".equalsIgnoreCase(tiV.trim()))) {
                    it.remove();
                    continue;
                }
                String pn = row.get("provider_name");
                if (pn == null || pn.trim().isEmpty() || "null".equalsIgnoreCase(pn.trim())) {
                    String on = row.get("owner_name");
                    row.put("provider_name", (on != null && !on.trim().isEmpty() && !"null".equalsIgnoreCase(on.trim()))
                            ? on.trim() : "Prestataire BizNiger");
                }
                String phV = row.get("phone");
                if (phV == null || phV.trim().isEmpty() || "null".equalsIgnoreCase(phV.trim())) {
                    row.put("phone", "Non renseigné");
                    row.put("seller_phone", "Non renseigné");
                }
            }
        } catch (Exception ignored) {}
    }


    private String generateOrderReference() {
        String datePart = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.FRANCE)
                .format(new java.util.Date());
        int codePart = 1000 + new java.util.Random().nextInt(9000);
        return "BN-" + datePart + "-" + codePart;
    }

    private String generateConfirmationCode() {
        int pin = 100000 + new java.util.Random().nextInt(900000);
        String raw = String.valueOf(pin);
        return raw.substring(0, 3) + " " + raw.substring(3);
    }

    private void showOrderReceiptDialog(
            final String orderRef,
            final String confirmationCode,
            final String itemTitle,
            final String itemType,
            final String quantityOrNote,
            final String priceFcfa,
            final String city,
            final String sellerName
    ) {
        if (db != null) {
            db.saveOrderReceipt(orderRef, confirmationCode, itemTitle, itemType, quantityOrNote, priceFcfa, city, sellerName);
        }

        final String safeTitle = (itemTitle == null || itemTitle.trim().isEmpty()) ? "Article / Service" : itemTitle.trim();
        final String safeType = (itemType == null || itemType.trim().isEmpty()) ? "Commande" : itemType.trim();
        final String safeNote = (quantityOrNote == null || quantityOrNote.trim().isEmpty()) ? "Standard" : quantityOrNote.trim();
        final String safePrice = (priceFcfa == null || priceFcfa.trim().isEmpty()) ? "À convenir" : priceFcfa.trim() + " FCFA";
        final String safeCity = (city == null || city.trim().isEmpty()) ? "Niamey" : city.trim();
        final String safeSeller = (sellerName == null || sellerName.trim().isEmpty()) ? "Boutique BizNiger" : sellerName.trim();
        final String dateStr = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.FRANCE)
                .format(new java.util.Date());

        final String receiptText =
                "RECU BIZNIGER\n" +
                "Ref : " + orderRef + "\n" +
                "Date : " + dateStr + "\n" +
                "------------------------\n" +
                "Type : " + safeType + "\n" +
                "Article : " + safeTitle + "\n" +
                "Details : " + safeNote + "\n" +
                "Montant : " + safePrice + "\n" +
                "Ville : " + safeCity + "\n" +
                "Vendeur : " + safeSeller + "\n" +
                "------------------------\n" +
                "CODE CONFIRMATION : " + confirmationCode + "\n" +
                "A communiquer lors de la remise.";

        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        android.widget.LinearLayout container = new android.widget.LinearLayout(this);
        container.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad, pad, pad);

        android.widget.TextView tvHeader = new android.widget.TextView(this);
        tvHeader.setText("Reference : " + orderRef + "\nDate : " + dateStr);
        tvHeader.setTextSize(13f);
        container.addView(tvHeader);

        android.widget.TextView tvDetails = new android.widget.TextView(this);
        tvDetails.setText(
                "\n• Type : " + safeType +
                "\n• Article : " + safeTitle +
                "\n• Details / Quantite : " + safeNote +
                "\n• Montant : " + safePrice +
                "\n• Ville : " + safeCity +
                "\n• Boutique / Vendeur : " + safeSeller
        );
        tvDetails.setTextSize(15f);
        tvDetails.setPadding(0, pad / 2, 0, pad);
        container.addView(tvDetails);

        android.widget.TextView tvCodeLabel = new android.widget.TextView(this);
        tvCodeLabel.setText("CODE DE CONFIRMATION");
        tvCodeLabel.setTextSize(12f);
        tvCodeLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        container.addView(tvCodeLabel);

        android.widget.TextView tvCodeValue = new android.widget.TextView(this);
        tvCodeValue.setText(confirmationCode);
        tvCodeValue.setTextSize(28f);
        tvCodeValue.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        tvCodeValue.setGravity(android.view.Gravity.CENTER);
        tvCodeValue.setPadding(0, pad / 2, 0, pad / 2);
        container.addView(tvCodeValue);

        android.widget.TextView tvHint = new android.widget.TextView(this);
        tvHint.setText("Faites verifier ce code au moment de la reception ou du paiement.");
        tvHint.setTextSize(12f);
        container.addView(tvHint);

        scrollView.addView(container);

        new AlertDialog.Builder(this)
                .setTitle("Recu de commande BizNiger")
                .setView(scrollView)
                .setPositiveButton("Partager recu", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        android.content.Intent shareIntent = new android.content.Intent(android.content.Intent.ACTION_SEND);
                        shareIntent.setType("text/plain");
                        shareIntent.putExtra(android.content.Intent.EXTRA_TEXT, receiptText);
                        startActivity(android.content.Intent.createChooser(shareIntent, "Partager le recu BizNiger"));
                    }
                })
                .setNeutralButton("Copier code", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        android.content.ClipboardManager clipboard =
                                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        if (clipboard != null) {
                            android.content.ClipData clip = android.content.ClipData.newPlainText(
                                    "Code confirmation BizNiger", confirmationCode);
                            clipboard.setPrimaryClip(clip);
                            Toast.makeText(MainActivity.this, "Code copie : " + confirmationCode, Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Fermer", null)
                .show();
    }


    private void showReceiptsHistoryDialog() {
        if (db == null) return;
        final java.util.List<java.util.Map<String, String>> receipts = db.getAllOrderReceipts();
        if (receipts == null || receipts.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("Mes Reçus").setMessage("Aucun reçu enregistré pour le moment.").setPositiveButton("OK", null).show();
            return;
        }
        final String[] labels = new String[receipts.size()];
        for (int i = 0; i < receipts.size(); i++) {
            java.util.Map<String, String> r = receipts.get(i);
            String st = "CONFIRME".equalsIgnoreCase(r.get("status")) ? "CONFIRME" : "EN ATTENTE";
            String ref = r.get("order_ref") != null ? r.get("order_ref") : "";
            String title = r.get("item_title") != null ? r.get("item_title") : "";
            String dt = r.get("created_at") != null ? r.get("created_at") : "";
            labels[i] = "[" + st + "] " + ref + " - " + title + (dt.isEmpty() ? "" : " (" + dt + ")");
        }
        new AlertDialog.Builder(this).setTitle("Mes Reçus (" + receipts.size() + ")").setItems(labels, (dialog, which) -> {
            final java.util.Map<String, String> item = receipts.get(which);
            final String ref = item.get("order_ref") != null ? item.get("order_ref") : "";
            final String code = item.get("confirm_code") != null ? item.get("confirm_code") : "";
            final String title = item.get("item_title") != null ? item.get("item_title") : "";
            final String type = item.get("item_type") != null ? item.get("item_type") : "";
            final String note = item.get("quantity_note") != null ? item.get("quantity_note") : "";
            final String price = item.get("price_fcfa") != null ? item.get("price_fcfa") : "";
            final String city = item.get("city") != null ? item.get("city") : "";
            final String seller = item.get("seller_name") != null ? item.get("seller_name") : "";
            final String status = item.get("status") != null ? item.get("status") : "EN_ATTENTE";
            String nl = System.getProperty("line.separator");
            String summary = "Référence : " + ref + nl + "Statut : " + status + nl + "Article : " + title + (type.isEmpty() ? "" : " (" + type + ")") + (price.isEmpty() ? "" : nl + "Montant : " + price + " FCFA") + (city.isEmpty() ? "" : nl + "Ville : " + city) + (seller.isEmpty() ? "" : nl + "Vendeur : " + seller) + (note.isEmpty() ? "" : nl + "Détail : " + note);
            new AlertDialog.Builder(this).setTitle("Reçu " + ref).setMessage(summary).setPositiveButton("Vérifier code (6 chiffres)", (d2, w2) -> {
                final android.widget.EditText etCode = new android.widget.EditText(this);
                etCode.setHint("Saisir le code à 6 chiffres");
                etCode.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                new AlertDialog.Builder(this).setTitle("Confirmation " + ref).setView(etCode).setPositiveButton("Confirmer", (d3, w3) -> {
                    String typed = etCode.getText().toString().trim();
                    boolean ok = db.verifyAndConfirmReceipt(ref, typed);
                    Toast.makeText(this, ok ? "Code valide ! Commande marquée CONFIRME." : "Code incorrect ou invalide.", ok ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT).show();
                    showReceiptsHistoryDialog();
                }).setNegativeButton("Annuler", null).show();
            }).setNeutralButton("WhatsApp", (d2, w2) -> {
                                String waText = "Reçu BizNiger" + nl + "Réf : " + ref + nl + "Statut : " + status + nl + "Code confirmation : " + code + nl + "Article : " + title + (price.isEmpty() ? "" : nl + "Montant : " + price + " FCFA") + (city.isEmpty() ? "" : nl + "Ville : " + city) + (seller.isEmpty() ? "" : nl + "Vendeur : " + seller);
                                final android.widget.EditText etWaPhone = new android.widget.EditText(this);
                                etWaPhone.setHint("Numéro WhatsApp (ex: 90123456)");
                                etWaPhone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
                                new AlertDialog.Builder(this).setTitle("Envoyer sur WhatsApp").setMessage("Destinataire (optionnel, sinon choix du contact) :").setView(etWaPhone).setPositiveButton("Ouvrir WhatsApp", (d3, w3) -> {
                                    String rawPhone = etWaPhone.getText().toString().trim().replaceAll("[^0-9]", "");
                                    if (!rawPhone.isEmpty()) {
                                        openWhatsapp(rawPhone, waText);
                                    } else {
                                        android.content.Intent waIntent = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/?text=" + android.net.Uri.encode(waText)));
                                        startActivity(waIntent);
                                    }
                                }).setNeutralButton("Autre app", (d3, w3) -> {
                                    android.content.Intent sendIntent = new android.content.Intent(android.content.Intent.ACTION_SEND);
                                    sendIntent.setType("text/plain");
                                    sendIntent.putExtra(android.content.Intent.EXTRA_TEXT, waText);
                                    startActivity(android.content.Intent.createChooser(sendIntent, "Partager le reçu"));
                                }).setNegativeButton("Annuler", null).show();
                            }).setNeutralButton("Partager_old", (d2, w2) -> {
                String shareBody = "Reçu BizNiger" + nl + "Réf : " + ref + nl + "Statut : " + status + nl + "Code confirmation : " + code + nl + "Article : " + title + (price.isEmpty() ? "" : nl + "Montant : " + price + " FCFA") + (city.isEmpty() ? "" : nl + "Ville : " + city) + (seller.isEmpty() ? "" : nl + "Vendeur : " + seller);
                android.content.Intent sendIntent = new android.content.Intent(android.content.Intent.ACTION_SEND);
                sendIntent.setType("text/plain");
                sendIntent.putExtra(android.content.Intent.EXTRA_TEXT, shareBody);
                startActivity(android.content.Intent.createChooser(sendIntent, "Partager le reçu"));
            }).setNegativeButton("Fermer", null).show();
        }).setNegativeButton("Fermer", null).show();
    }

    private void refreshShopFinancePanel() {
        if (db == null || tabShopContainer == null) return;
        android.view.View panel = tabShopContainer.findViewWithTag("shop_finance_panel");
        if (panel == null) return;
        android.widget.TextView tvStats = panel.findViewWithTag("shop_finance_stats");
        if (tvStats == null) return;

        long gains = 0L;
        long expenses = 0L;
        int count = 0;
        java.util.List<java.util.Map<String, String>> rows = db.getShopLedgerEntries();
        if (rows != null) {
            count = rows.size();
            for (java.util.Map<String, String> r : rows) {
                long amt = 0L;
                try { amt = Long.parseLong(r.get("amount_fcfa")); } catch (Exception ignored) {}
                if ("DEPENSE".equalsIgnoreCase(r.get("entry_type"))) {
                    expenses += amt;
                } else {
                    gains += amt;
                }
            }
        }
        long net = gains - expenses;
        long marginPct = gains > 0L ? (net * 100L) / gains : 0L;
        String nl = System.getProperty("line.separator");
        String txt = "Caisse Boutique (" + count + " op.)" + nl
                + "Gains : " + gains + " FCFA | Dépenses : " + expenses + " FCFA" + nl
                + "Bénéfice net : " + net + " FCFA (Marge : " + marginPct + "%)";
        tvStats.setText(txt);
        tvStats.setTextColor(net >= 0L ? 0xFF14532D : 0xFF991B1B);
    }

    private void showAddLedgerEntryDialog(final String type) {
        if (db == null) return;
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(24, 12, 24, 0);

        final android.widget.EditText etAmt = new android.widget.EditText(this);
        etAmt.setHint("Montant en FCFA");
        etAmt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        box.addView(etAmt);

        final android.widget.EditText etNote = new android.widget.EditText(this);
        etNote.setHint("Libellé (ex: Vente riz, Stock, Livraison)");
        box.addView(etNote);

        String title = "DEPENSE".equalsIgnoreCase(type) ? "Ajouter une dépense" : "Ajouter un gain";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("Enregistrer", (d, w) -> {
                    String rawAmt = etAmt.getText().toString().trim().replaceAll("[^0-9]", "");
                    long amt = 0L;
                    try {
                        if (!rawAmt.isEmpty()) amt = Long.parseLong(rawAmt);
                    } catch (Exception ignored) {
                        amt = -1L;
                    }
                    if (amt <= 0L || amt > 100000000L) {
                        Toast.makeText(this, "Montant invalide (1 à 100 000 000 FCFA).", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String note = etNote.getText().toString().trim().replaceAll("\s+".replace("\\\\", "\\"), " ");
                    if (note.length() < 2) {
                        Toast.makeText(this, "Ajoutez un libellé (2 caractères minimum).", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (note.length() > 120) {
                        note = note.substring(0, 120).trim();
                    }
                    long id = db.addShopLedgerEntry(type, amt, note);
                    if (id > 0L) {
                        refreshShopFinancePanel();
                        Toast.makeText(this, "Opération enregistrée.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void showShopLedgerDialog() {
        if (db == null) return;
        final java.util.List<java.util.Map<String, String>> rows = db.getShopLedgerEntries();
        if (rows == null || rows.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Journal Boutique")
                    .setMessage("Aucune opération enregistrée.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        final String[] labels = new String[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            java.util.Map<String, String> r = rows.get(i);
            String t = "DEPENSE".equalsIgnoreCase(r.get("entry_type")) ? "- DEPENSE" : "+ GAIN";
            String a = r.get("amount_fcfa") != null ? r.get("amount_fcfa") : "0";
            String n = r.get("note") != null && !r.get("note").isEmpty() ? r.get("note") : "Sans libellé";
            String dt = r.get("created_at") != null ? r.get("created_at") : "";
            labels[i] = t + " : " + a + " FCFA - " + n + (dt.isEmpty() ? "" : " (" + dt + ")");
        }
        new AlertDialog.Builder(this)
                .setTitle("Journal Boutique (" + rows.size() + ")")
                .setItems(labels, (d, which) -> {
                    final java.util.Map<String, String> chosen = rows.get(which);
                    long rowId = -1L;
                    try { rowId = Long.parseLong(chosen.get("id")); } catch (Exception ignored) {}
                    final long delId = rowId;
                    new AlertDialog.Builder(this)
                            .setTitle("Supprimer cette ligne ?")
                            .setMessage(labels[which])
                            .setPositiveButton("Supprimer", (d2, w2) -> {
                                if (delId > 0L && db.deleteShopLedgerEntry(delId)) {
                                    refreshShopFinancePanel();
                                    Toast.makeText(this, "Ligne supprimée.", Toast.LENGTH_SHORT).show();
                                    showShopLedgerDialog();
                                }
                            })
                            .setNegativeButton("Annuler", null)
                            .show();
                })
                .setNegativeButton("Fermer", null)
                .show();
    }

    private void shareShopLedgerWhatsapp() {
        if (db == null) return;
        long gains = 0L;
        long expenses = 0L;
        java.util.List<java.util.Map<String, String>> rows = db.getShopLedgerEntries();
        if (rows != null) {
            for (java.util.Map<String, String> r : rows) {
                long amt = 0L;
                try { amt = Long.parseLong(r.get("amount_fcfa")); } catch (Exception ignored) {}
                if ("DEPENSE".equalsIgnoreCase(r.get("entry_type"))) expenses += amt;
                else gains += amt;
            }
        }
        long net = gains - expenses;
        long marginPct = gains > 0L ? (net * 100L) / gains : 0L;
        String nl = System.getProperty("line.separator");
        String msg = "Bilan Boutique BizNiger" + nl
                + "Gains : " + gains + " FCFA" + nl
                + "Dépenses : " + expenses + " FCFA" + nl
                + "Bénéfice net : " + net + " FCFA" + nl
                + "Marge : " + marginPct + "%";
        openWhatsapp("", msg);
    }

    private void attachWelcomePromoCarousel() {
        try {
            if (tabServicesContainer == null) return;

            android.view.View existing = tabServicesContainer.findViewWithTag("bizniger_promo_wrapper");
            if (existing != null && tabServicesContainer instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) tabServicesContainer).removeView(existing);
            }

            float d = getResources().getDisplayMetrics().density;
            int outerPad = (int) (10 * d);
            int cardW = (int) (290 * d);
            int cardH = (int) (124 * d);
            int cardPad = (int) (14 * d);

            android.widget.LinearLayout wrapper = new android.widget.LinearLayout(this);
            wrapper.setTag("bizniger_promo_wrapper");
            wrapper.setOrientation(android.widget.LinearLayout.VERTICAL);
            wrapper.setPadding(0, (int) (6 * d), 0, (int) (8 * d));
            wrapper.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ));

            final android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(true);
            hsv.setOverScrollMode(android.view.View.OVER_SCROLL_ALWAYS);
            hsv.setFillViewport(false);
            hsv.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ));

            final android.widget.LinearLayout row = new android.widget.LinearLayout(this);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            row.setPadding(outerPad, 0, outerPad, (int) (4 * d));
            row.setLayoutParams(new android.widget.HorizontalScrollView.LayoutParams(
                    android.widget.HorizontalScrollView.LayoutParams.WRAP_CONTENT,
                    android.widget.HorizontalScrollView.LayoutParams.WRAP_CONTENT
            ));

            String[][] cards = new String[][]{
                {"Bienvenue sur BizNiger", "Découvrez boutiques et services fiables au Niger. Glissez ->", "card_bg_welcome", "SHOP", "app_logo"},
                {"Caisse & Bénéfices", "Suivez gains, dépenses et marges en FCFA + bilan WhatsApp.", "card_bg_caisse", "CAISSE", "app_logo"},
                {"Reçus & Commandes", "Créez et confirmez vos reçus clients facilement sur mobile.", "card_bg_recu", "RECU", "app_logo"},
                {"Partagez BizNiger", "Faites connaître BizNiger à vos clients et vendeurs.", "card_bg_share", "SHARE", "app_logo"}
            };

            final int count = cards.length;
            final android.widget.TextView[] dots = new android.widget.TextView[count];

            for (int i = 0; i < count; i++) {
                final String title = cards[i][0];
                final String desc = cards[i][1];
                final String bgImgName = cards[i][2];
                final String action = cards[i][3];
                final String iconName = cards[i][4];

                android.widget.FrameLayout cardContainer = new android.widget.FrameLayout(this);
                cardContainer.setClickable(true);
                cardContainer.setFocusable(true);

                android.widget.ImageView bgIv = new android.widget.ImageView(this);
                bgIv.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                ));
                bgIv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                android.graphics.Bitmap cardBgBmp = loadAssetPromoBitmap("promo_bg_" + (i + 1) + ".png", Math.max(cardW, cardH));
                if (cardBgBmp != null) {
                    bgIv.setImageBitmap(cardBgBmp);
                } else {
                    bgIv.setBackgroundColor(android.graphics.Color.parseColor("#1B5E20"));
                }
                cardContainer.addView(bgIv);

                // Voile sombre leger pour garantir la lisibilite du texte sur l image
                android.view.View scrim = new android.view.View(this);
                scrim.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                ));
                scrim.setBackgroundColor(android.graphics.Color.parseColor("#88000000"));
                cardContainer.addView(scrim);

                android.widget.LinearLayout content = new android.widget.LinearLayout(this);
                content.setOrientation(android.widget.LinearLayout.VERTICAL);
                content.setPadding(cardPad, cardPad, cardPad, cardPad);
                content.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                ));

                android.widget.LinearLayout topRow = new android.widget.LinearLayout(this);
                topRow.setOrientation(android.widget.LinearLayout.HORIZONTAL);
                topRow.setGravity(android.view.Gravity.CENTER_VERTICAL);

                android.widget.ImageView iv = new android.widget.ImageView(this);
                int iconSize = (int) (32 * d);
                android.widget.LinearLayout.LayoutParams ivLp = new android.widget.LinearLayout.LayoutParams(iconSize, iconSize);
                ivLp.setMargins(0, 0, (int) (10 * d), 0);
                iv.setLayoutParams(ivLp);
                iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                android.graphics.Bitmap bmp = decodeScaledDrawable(iconName, Math.max(48, iconSize * 2));
                if (bmp != null) {
                    iv.setImageBitmap(bmp);
                } else {
                    iv.setImageResource(android.R.drawable.ic_menu_gallery);
                    iv.setColorFilter(android.graphics.Color.WHITE);
                }
                topRow.addView(iv);

                android.widget.TextView tvTitle = new android.widget.TextView(this);
                tvTitle.setText(title);
                tvTitle.setTextColor(android.graphics.Color.WHITE);
                tvTitle.setTextSize(15f);
                tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
                topRow.addView(tvTitle);

                content.addView(topRow);

                android.widget.TextView tvDesc = new android.widget.TextView(this);
                tvDesc.setText(desc);
                tvDesc.setTextColor(android.graphics.Color.parseColor("#FFFFFF"));
                tvDesc.setTextSize(12.5f);
                android.widget.LinearLayout.LayoutParams descLp = new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                );
                descLp.setMargins(0, (int) (8 * d), 0, 0);
                tvDesc.setLayoutParams(descLp);
                content.addView(tvDesc);

                try {
                    String assetName = "promo_bg_" + (i + 1) + ".png";
                    int reqPx = Math.max(cardW, cardH);
                    android.graphics.Bitmap promoBmp = loadAssetPromoBitmap(assetName, reqPx);
                    if (promoBmp == null) {
                        promoBmp = decodeScaledDrawable("promo_bg_" + (i + 1), reqPx);
                    }
                    if (promoBmp != null) {
                        android.graphics.drawable.BitmapDrawable bgDrw = new android.graphics.drawable.BitmapDrawable(getResources(), promoBmp);
                        bgDrw.setGravity(android.view.Gravity.FILL);
                        cardContainer.setBackground(bgDrw);
                    }
                } catch (Exception ignored) {}
                cardContainer.addView(content);

                cardContainer.setOnClickListener(v -> {
                    if ("SHOP".equals(action)) {
                        if (navTabShop != null) navTabShop.performClick();
                    } else if ("CAISSE".equals(action)) {
                        if (navTabShop != null) navTabShop.performClick();
                        android.content.SharedPreferences spSales = getSharedPreferences("bizniger_sales_prefs", MODE_PRIVATE);
                        long totalCa = spSales.getLong("total_ca", 0L);
                        int orderCount = spSales.getInt("order_count", 0);
                        int marginPct = spSales.getInt("profit_margin_pct", 25);
                        long netProfit = Math.round(totalCa * (marginPct / 100.0));
                        String resumeMsg = "Commandes enregistrées : " + orderCount
                                + "\nChiffre d'affaires (CA) : " + totalCa + " FCFA"
                                + "\nBénéfice net estimé (" + marginPct + "%) : " + netProfit + " FCFA";
                        new AlertDialog.Builder(this)
                                .setTitle("Caisse Boutique — Bilan")
                                .setMessage(resumeMsg)
                                .setPositiveButton("OK", null)
                                .setNegativeButton("Réinitialiser", (dlg, which) -> {
                                    spSales.edit().putLong("total_ca", 0L).putInt("order_count", 0).apply();
                                    android.widget.Toast.makeText(this, "Caisse remise à zéro", android.widget.Toast.LENGTH_SHORT).show();
                                })
                                .setNeutralButton("Partager WhatsApp", (dlg, which) -> {
                                    String waText = "📊 *Bilan Caisse Boutique — BizNiger*\n"
                                            + "• Commandes : " + orderCount + "\n"
                                            + "• Chiffre d'affaires : *" + totalCa + " FCFA*\n"
                                            + "• Bénéfice net estimé (" + marginPct + "%) : *" + netProfit + " FCFA*";
                                    android.content.Intent waI = new android.content.Intent(android.content.Intent.ACTION_SEND);
                                    waI.setType("text/plain");
                                    waI.putExtra(android.content.Intent.EXTRA_TEXT, waText);
                                    waI.setPackage("com.whatsapp");
                                    try {
                                        startActivity(waI);
                                    } catch (Exception e) {
                                        waI.setPackage(null);
                                        startActivity(android.content.Intent.createChooser(waI, "Partager le bilan de caisse"));
                                    }
                                })
                                .show();
                    } else if ("RECU".equals(action)) {
                        if (navTabPublish != null) navTabPublish.performClick();
                    } else if ("SHARE".equals(action)) {
                        android.content.Intent sendIntent = new android.content.Intent(android.content.Intent.ACTION_SEND);
                        sendIntent.setType("text/plain");
                        sendIntent.putExtra(android.content.Intent.EXTRA_TEXT, "Découvrez BizNiger pour acheter, vendre et suivre votre activité au Niger !");
                        startActivity(android.content.Intent.createChooser(sendIntent, "Partager BizNiger"));
                    }
                });

                android.widget.LinearLayout.LayoutParams cardLp = new android.widget.LinearLayout.LayoutParams(cardW, cardH);
                cardLp.setMargins(0, 0, (int) (12 * d), 0);
                row.addView(cardContainer, cardLp);
            }

            hsv.addView(row);
            wrapper.addView(hsv);

            android.widget.LinearLayout dotsRow = new android.widget.LinearLayout(this);
            dotsRow.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            dotsRow.setGravity(android.view.Gravity.CENTER);
            dotsRow.setPadding(0, (int) (4 * d), 0, 0);
            for (int i = 0; i < count; i++) {
                android.widget.TextView dot = new android.widget.TextView(this);
                dot.setText(i == 0 ? "● " : "○ ");
                dot.setTextColor(i == 0 ? android.graphics.Color.parseColor("#1B5E20") : android.graphics.Color.parseColor("#9E9E9E"));
                dot.setTextSize(12f);
                dots[i] = dot;
                dotsRow.addView(dot);
            }
            wrapper.addView(dotsRow);

            hsv.getViewTreeObserver().addOnScrollChangedListener(() -> {
                int step = cardW + (int) (12 * d);
                if (step <= 0) return;
                int active = Math.max(0, Math.min(count - 1, Math.round((float) hsv.getScrollX() / step)));
                for (int i = 0; i < count; i++) {
                    dots[i].setText(i == active ? "● " : "○ ");
                    dots[i].setTextColor(i == active ? android.graphics.Color.parseColor("#1B5E20") : android.graphics.Color.parseColor("#9E9E9E"));
                }
            });

            if (tabServicesContainer instanceof android.widget.LinearLayout) {
                ((android.widget.LinearLayout) tabServicesContainer).addView(wrapper, 0);
            } else if (tabServicesContainer instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) tabServicesContainer).addView(wrapper, 0);
            }

            final int scrollStep = cardW + (int) (12 * d);
            hsv.setOnTouchListener((v, event) -> {
                int act = event.getActionMasked();
                if (act == android.view.MotionEvent.ACTION_DOWN || act == android.view.MotionEvent.ACTION_MOVE) {
                    stopPromoAutoScroll();
                } else if (act == android.view.MotionEvent.ACTION_UP || act == android.view.MotionEvent.ACTION_CANCEL) {
                    startPromoAutoScroll();
                }
                return false;
            });

            promoAutoRunnable = new Runnable() {
                @Override
                public void run() {
                    try {
                        if (hsv.getWindowToken() != null && scrollStep > 0) {
                            promoCurrentIndex = (promoCurrentIndex + 1) % count;
                            int targetX = promoCurrentIndex * scrollStep;
                            hsv.smoothScrollTo(targetX, 0);
                        }
                    } catch (Exception ignored) {}
                    if (promoAutoHandler != null) {
                        promoAutoHandler.postDelayed(this, 4000L);
                    }
                }
            };
            startPromoAutoScroll();
        } catch (Exception ignored) {}
    }

    private android.graphics.Bitmap loadAssetPromoBitmap(String assetName, int reqMaxPx) {
        try (java.io.InputStream is = getAssets().open(assetName)) {
            android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
            opts.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
            android.graphics.Bitmap raw = android.graphics.BitmapFactory.decodeStream(is, null, opts);
            if (raw == null) return null;
            int w = raw.getWidth(), h = raw.getHeight();
            int maxDim = Math.max(w, h);
            if (reqMaxPx > 0 && maxDim > reqMaxPx) {
                float scale = (float) reqMaxPx / (float) maxDim;
                android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(
                        raw, Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), true);
                if (scaled != raw) raw.recycle();
                return scaled;
            }
            return raw;
        } catch (Exception ignored) {
            return null;
        }
    }

    private android.graphics.Bitmap decodeScaledDrawable(String name, int reqPx) {
        try {
            if (name == null || name.isEmpty()) return null;
            int id = getResources().getIdentifier(name, "drawable", getPackageName());
            if (id == 0) return null;
            android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeResource(getResources(), id, opts);
            int sample = 1;
            while ((opts.outWidth / sample) > reqPx * 2 || (opts.outHeight / sample) > reqPx * 2) {
                sample *= 2;
            }
            android.graphics.BitmapFactory.Options decOpts = new android.graphics.BitmapFactory.Options();
            decOpts.inSampleSize = Math.max(1, sample);
            android.graphics.Bitmap raw = android.graphics.BitmapFactory.decodeResource(getResources(), id, decOpts);
            if (raw == null) return null;
            android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(raw, reqPx, reqPx, true);
            if (scaled != raw) raw.recycle();
            return scaled;
        } catch (Exception e) {
            return null;
        }
    }

    private void startPromoAutoScroll() {
        try {
            if (promoAutoHandler != null && promoAutoRunnable != null) {
                promoAutoHandler.removeCallbacks(promoAutoRunnable);
                promoAutoHandler.postDelayed(promoAutoRunnable, 4000L);
            }
        } catch (Exception ignored) {}
    }

    private void stopPromoAutoScroll() {
        try {
            if (promoAutoHandler != null && promoAutoRunnable != null) {
                promoAutoHandler.removeCallbacks(promoAutoRunnable);
            }
        } catch (Exception ignored) {}
    }


    private void attachShopSubscriptionBanner() {
        try {
            if (tabShopContainer == null || db == null || currentUserId == -1) return;

            android.view.View existing = tabShopContainer.findViewWithTag("bizniger_sub_banner");
            if (existing != null && tabShopContainer instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) tabShopContainer).removeView(existing);
            }

            java.util.Map<String, Object> st = db.getShopSubscriptionStatus(currentUserId);
            boolean isActive = Boolean.TRUE.equals(st.get("is_active"));
            boolean isPremium = Boolean.TRUE.equals(st.get("is_premium"));
            int daysLeft = st.get("days_left") instanceof Integer ? (Integer) st.get("days_left") : 0;

            float d = getResources().getDisplayMetrics().density;
            int pad = (int) (12 * d);

            android.widget.LinearLayout banner = new android.widget.LinearLayout(this);
            banner.setTag("bizniger_sub_banner");
            banner.setOrientation(android.widget.LinearLayout.VERTICAL);
            banner.setPadding(pad, pad, pad, pad);

            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setCornerRadius(12 * d);
            if (isPremium) {
                gd.setColor(android.graphics.Color.parseColor("#1B5E20"));
            } else if (isActive) {
                gd.setColor(android.graphics.Color.parseColor("#0D47A1"));
            } else {
                gd.setColor(android.graphics.Color.parseColor("#B71C1C"));
            }
            banner.setBackground(gd);

            android.widget.LinearLayout.LayoutParams bLp = new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            );
            bLp.setMargins((int) (8 * d), (int) (8 * d), (int) (8 * d), (int) (8 * d));
            banner.setLayoutParams(bLp);

            String titleTxt = isPremium
                    ? "Boutique Premium active (" + daysLeft + " j restants)"
                    : (isActive
                        ? "Essai gratuit Boutique : " + daysLeft + " jour(s) restant(s)"
                        : "Essai de 30 jours terminé — Premium requis");

            String subTxt = isPremium
                    ? "Votre boutique et vos outils de gestion sont actifs."
                    : (isActive
                        ? "Profitez de votre mois d'essai gratuit, puis passez à Premium."
                        : "Renouvelez votre abonnement Premium pour continuer à gérer votre boutique.");

            android.widget.TextView tvTitle = new android.widget.TextView(this);
            tvTitle.setText(titleTxt);
            tvTitle.setTextColor(android.graphics.Color.WHITE);
            tvTitle.setTextSize(14.5f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            banner.addView(tvTitle);

            android.widget.TextView tvSub = new android.widget.TextView(this);
            tvSub.setText(subTxt);
            tvSub.setTextColor(android.graphics.Color.parseColor("#F5F5F5"));
            tvSub.setTextSize(12f);
            android.widget.LinearLayout.LayoutParams sLp = new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            );
            sLp.setMargins(0, (int) (4 * d), 0, (int) (8 * d));
            tvSub.setLayoutParams(sLp);
            banner.addView(tvSub);

            android.widget.Button btnPrem = new android.widget.Button(this);
            btnPrem.setText(isPremium ? "Gérer / Prolonger Premium" : "Passer à Premium");
            btnPrem.setAllCaps(false);
            btnPrem.setOnClickListener(v -> showUpgradePremiumDialog(currentUserId, daysLeft, isPremium));
            banner.addView(btnPrem);

            if (tabShopContainer instanceof android.widget.LinearLayout) {
                ((android.widget.LinearLayout) tabShopContainer).addView(banner, 0);
            } else if (tabShopContainer instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) tabShopContainer).addView(banner, 0);
            }
        } catch (Exception ignored) {}
    }

    private void showUpgradePremiumDialog(int userId, int daysLeft, boolean isPremium) {
        String msg = "Compte vendeur ID : " + userId + "\n"
                + "Statut actuel : " + (isPremium ? "Premium (" + daysLeft + " j restants)" : (daysLeft > 0 ? "Essai 30j (" + daysLeft + " j restants)" : "Expiré")) + "\n\n"
                + "Pour activer ou renouveler votre abonnement Boutique Premium :\n"
                + "1. Effectuez votre règlement (ex. MyNita / Amanata / espèces).\n"
                + "2. Envoyez votre ID vendeur (" + userId + ") et la référence de paiement à l'administrateur.";

        new android.app.AlertDialog.Builder(this)
                .setTitle("Abonnement Boutique Premium")
                .setMessage(msg)
                .setPositiveButton("Envoyer demande (Partager)", (d, w) -> {
                    android.content.Intent sendIntent = new android.content.Intent(android.content.Intent.ACTION_SEND);
                    sendIntent.setType("text/plain");
                    sendIntent.putExtra(android.content.Intent.EXTRA_TEXT,
                            "Bonjour Admin BizNiger, je souhaite activer/renouveler l'abonnement Boutique Premium pour l'ID vendeur : " + userId + ".");
                    startActivity(android.content.Intent.createChooser(sendIntent, "Contacter l'administrateur"));
                })
                .setNegativeButton("Fermer", null)
                .show();
    }

}
