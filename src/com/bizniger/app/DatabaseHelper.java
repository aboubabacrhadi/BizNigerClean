package com.bizniger.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "bizniger_app.db";
    private static final int DB_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        attachContextForDeletes(context);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "phone TEXT UNIQUE NOT NULL, " +
                "city TEXT NOT NULL, " +
                "address TEXT DEFAULT '', " +
                "bio TEXT DEFAULT '', " +
                "avatar_uri TEXT DEFAULT '', " +
                "password TEXT NOT NULL, " +
                "status TEXT DEFAULT 'ACTIVE')");

        db.execSQL("CREATE TABLE shops (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER UNIQUE NOT NULL, " +
                "shop_name TEXT NOT NULL, " +
                "shop_desc TEXT NOT NULL, " +
                "city TEXT NOT NULL, " +
                "phone TEXT NOT NULL)");

        db.execSQL("CREATE TABLE services (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "provider_name TEXT NOT NULL, " +
                "provider_phone TEXT NOT NULL, " +
                "city TEXT NOT NULL, " +
                "category TEXT NOT NULL, " +
                "title TEXT NOT NULL, " +
                "price INTEGER NOT NULL, " +
                "description TEXT NOT NULL)");

        db.execSQL("CREATE TABLE products (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "shop_name TEXT NOT NULL, " +
                "seller_phone TEXT NOT NULL, " +
                "city TEXT NOT NULL, " +
                "category TEXT NOT NULL, " +
                "name TEXT NOT NULL, " +
                "price INTEGER NOT NULL, " +
                "photo_uri TEXT DEFAULT '', " +
                "description TEXT NOT NULL)");

        db.execSQL("CREATE TABLE requests (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "target_user_id INTEGER NOT NULL, " +
                "sender_name TEXT NOT NULL, " +
                "sender_phone TEXT NOT NULL, " +
                "item_type TEXT NOT NULL, " +
                "item_title TEXT NOT NULL, " +
                "message TEXT NOT NULL, " +
                "status TEXT DEFAULT 'En attente')");
        db.execSQL("CREATE TABLE IF NOT EXISTS shop_ledger (id INTEGER PRIMARY KEY AUTOINCREMENT, entry_type TEXT, amount_fcfa INTEGER, note TEXT, created_at TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS order_receipts (" + "id INTEGER PRIMARY KEY AUTOINCREMENT, " + "order_ref TEXT NOT NULL, " + "confirm_code TEXT NOT NULL, " + "item_title TEXT NOT NULL, " + "item_type TEXT NOT NULL, " + "quantity_note TEXT DEFAULT '', " + "price_fcfa TEXT DEFAULT '', " + "city TEXT DEFAULT '', " + "seller_name TEXT DEFAULT '', " + "status TEXT DEFAULT 'EN_ATTENTE', " + "created_at TEXT NOT NULL)");
        ContentValues u1 = new ContentValues();
        u1.put("name", "Sahel BTP et Froid");
        u1.put("phone", "90102030");
        u1.put("city", "Niamey");
        u1.put("address", "Plateau, Niamey");
        u1.put("bio", "Électricité, froid/climatisation et travaux bâtiment.");
        u1.put("password", "1234");
        u1.put("status", "ACTIVE");
        long id1 = db.insert("users", null, u1);

        ContentValues sh1 = new ContentValues();
        sh1.put("user_id", id1);
        sh1.put("shop_name", "Boutique Sahel Électro");
        sh1.put("shop_desc", "Équipements, accessoires et matériel fiable à Niamey.");
        sh1.put("city", "Niamey");
        sh1.put("phone", "90102030");
        db.insert("shops", null, sh1);

        ContentValues sv1 = new ContentValues();
        sv1.put("user_id", id1);
        sv1.put("provider_name", "Sahel BTP et Froid");
        sv1.put("provider_phone", "90102030");
        sv1.put("city", "Niamey");
        sv1.put("category", "Maison et Entretien");
        sv1.put("title", "Entretien et réparation climatiseur / split");
        sv1.put("price", 12000);
        sv1.put("description", "Nettoyage complet, recharge gaz et diagnostic rapide à domicile.");
        db.insert("services", null, sv1);

        ContentValues pr1 = new ContentValues();
        pr1.put("user_id", id1);
        pr1.put("shop_name", "Boutique Sahel Électro");
        pr1.put("seller_phone", "90102030");
        pr1.put("city", "Niamey");
        pr1.put("category", "Téléphones et Électronique");
        pr1.put("name", "Onduleur 1000VA neuf");
        pr1.put("price", 45000);
        pr1.put("description", "Protection efficace contre les coupures de courant.");
        db.insert("products", null, pr1);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("CREATE TABLE IF NOT EXISTS order_receipts (" + "id INTEGER PRIMARY KEY AUTOINCREMENT, " + "order_ref TEXT NOT NULL, " + "confirm_code TEXT NOT NULL, " + "item_title TEXT NOT NULL, " + "item_type TEXT NOT NULL, " + "quantity_note TEXT DEFAULT '', " + "price_fcfa TEXT DEFAULT '', " + "city TEXT DEFAULT '', " + "seller_name TEXT DEFAULT '', " + "status TEXT DEFAULT 'EN_ATTENTE', " + "created_at TEXT NOT NULL)");
        try { db.execSQL("ALTER TABLE requests ADD COLUMN status TEXT DEFAULT 'En attente'"); } catch (Exception ignored) {}
        db.execSQL("DROP TABLE IF EXISTS requests");
        db.execSQL("DROP TABLE IF EXISTS products");
        db.execSQL("DROP TABLE IF EXISTS services");
        db.execSQL("DROP TABLE IF EXISTS shops");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    public boolean registerUser(String name, String phone, String city, String address, String bio, String avatarUri, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("phone", phone.trim());
        cv.put("city", city.trim());
        cv.put("address", address.trim());
        cv.put("bio", bio.trim());
        cv.put("avatar_uri", avatarUri == null ? "" : avatarUri);
        cv.put("password", password);
        cv.put("status", "ACTIVE");
        return db.insert("users", null, cv) != -1;
    }

    public Map<String, String> loginUser(String phone, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, phone, city, address, bio, avatar_uri, status FROM users WHERE phone=? AND password=?",
                new String[]{phone.trim(), password});
        if (c.moveToFirst()) {
            Map<String, String> u = new HashMap<>();
            u.put("id", String.valueOf(c.getInt(0)));
            u.put("name", c.getString(1));
            u.put("phone", c.getString(2));
            u.put("city", c.getString(3));
            u.put("address", c.getString(4));
            u.put("bio", c.getString(5));
            u.put("avatar_uri", c.getString(6));
            u.put("status", c.getString(7));
            c.close();
            return u;
        }
        c.close();
        return null;
    }

    public Map<String, String> getUserById(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, phone, city, address, bio, avatar_uri, status FROM users WHERE id=?",
                new String[]{String.valueOf(userId)});
        if (c.moveToFirst()) {
            Map<String, String> u = new HashMap<>();
            u.put("id", String.valueOf(c.getInt(0)));
            u.put("name", c.getString(1));
            u.put("phone", c.getString(2));
            u.put("city", c.getString(3));
            u.put("address", c.getString(4));
            u.put("bio", c.getString(5));
            u.put("avatar_uri", c.getString(6));
            u.put("status", c.getString(7));
            c.close();
            return u;
        }
        c.close();
        return null;
    }

    public void updateUserProfile(int userId, String name, String city, String address, String bio, String avatarUri) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("city", city.trim());
        cv.put("address", address.trim());
        cv.put("bio", bio.trim());
        if (avatarUri != null && !avatarUri.isEmpty()) {
            cv.put("avatar_uri", avatarUri);
        }
        db.update("users", cv, "id=?", new String[]{String.valueOf(userId)});
    }

    public void saveOrUpdateShop(int userId, String shopName, String shopDesc, String city, String phone) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor c = db.rawQuery("SELECT id FROM shops WHERE user_id=?", new String[]{String.valueOf(userId)});
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("shop_name", shopName.trim());
        cv.put("shop_desc", shopDesc.trim());
        cv.put("city", city.trim());
        cv.put("phone", phone.trim());
        if (c.moveToFirst()) {
            db.update("shops", cv, "user_id=?", new String[]{String.valueOf(userId)});
        } else {
            db.insert("shops", null, cv);
        }
        c.close();
    }

    public Map<String, String> getShopByUserId(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT shop_name, shop_desc, city, phone FROM shops WHERE user_id=?",
                new String[]{String.valueOf(userId)});
        if (c.moveToFirst()) {
            Map<String, String> s = new HashMap<>();
            s.put("shop_name", c.getString(0));
            s.put("shop_desc", c.getString(1));
            s.put("city", c.getString(2));
            s.put("phone", c.getString(3));
            c.close();
            return s;
        }
        c.close();
        return null;
    }

    public boolean addService(int userId, String providerName, String providerPhone, String city,
                              String category, String title, int price, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("provider_name", providerName);
        cv.put("provider_phone", providerPhone);
        cv.put("city", city);
        cv.put("category", category);
        cv.put("title", title.trim());
        cv.put("price", price);
        cv.put("description", description.trim());
        return db.insert("services", null, cv) != -1;
    }

    public List<Map<String, String>> getFilteredServices(String query, String category, String city) {
        List<Map<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        StringBuilder sql = new StringBuilder(
                "SELECT s.id, s.user_id, s.title, s.category, s.price, s.description, s.provider_name, s.provider_phone, s.city " +
                "FROM services s LEFT JOIN users u ON s.user_id = u.id " +
                "WHERE (u.status IS NULL OR u.status = 'ACTIVE') ");
        List<String> args = new ArrayList<>();
        if (category != null && !category.equals("Toutes les prestations")) {
            sql.append("AND s.category = ? ");
            args.add(category);
        }
        if (city != null && !city.equals("Toutes les villes")) {
            sql.append("AND s.city = ? ");
            args.add(city);
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append("AND (s.title LIKE ? OR s.description LIKE ? OR s.provider_name LIKE ?) ");
            String q = "%" + query.trim() + "%";
            args.add(q);
            args.add(q);
            args.add(q);
        }
        sql.append("ORDER BY s.id DESC");
        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) {
            Map<String, String> item = new HashMap<>();
            item.put("id", String.valueOf(c.getInt(0)));
            item.put("user_id", String.valueOf(c.getInt(1)));
            item.put("title", c.getString(2));
            item.put("category", c.getString(3));
            item.put("price", String.valueOf(c.getInt(4)));
            item.put("description", c.getString(5));
            item.put("provider_name", c.getString(6));
            item.put("provider_phone", c.getString(7));
            item.put("city", c.getString(8));
            list.add(item);
        }
        c.close();
        return list;
    }

    public boolean addProduct(int userId, String shopName, String sellerPhone, String city,
                              String category, String name, int price, String photoUri, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("shop_name", shopName);
        cv.put("seller_phone", sellerPhone);
        cv.put("city", city);
        cv.put("category", category);
        cv.put("name", name.trim());
        cv.put("price", price);
        cv.put("photo_uri", photoUri == null ? "" : photoUri);
        cv.put("description", description.trim());
        return db.insert("products", null, cv) != -1;
    }

    public List<Map<String, String>> getFilteredProducts(String query, String category, String city) {
        List<Map<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        StringBuilder sql = new StringBuilder(
                "SELECT p.id, p.user_id, p.name, p.category, p.price, p.photo_uri, p.description, p.shop_name, p.seller_phone, p.city " +
                "FROM products p LEFT JOIN users u ON p.user_id = u.id " +
                "WHERE (u.status IS NULL OR u.status = 'ACTIVE') ");
        List<String> args = new ArrayList<>();
        if (category != null && !category.equals("Tous les produits")) {
            sql.append("AND p.category = ? ");
            args.add(category);
        }
        if (city != null && !city.equals("Toutes les villes")) {
            sql.append("AND p.city = ? ");
            args.add(city);
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append("AND (p.name LIKE ? OR p.description LIKE ? OR p.shop_name LIKE ?) ");
            String q = "%" + query.trim() + "%";
            args.add(q);
            args.add(q);
            args.add(q);
        }
        sql.append("ORDER BY p.id DESC");
        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) {
            Map<String, String> item = new HashMap<>();
            item.put("id", String.valueOf(c.getInt(0)));
            item.put("user_id", String.valueOf(c.getInt(1)));
            item.put("name", c.getString(2));
            item.put("category", c.getString(3));
            item.put("price", String.valueOf(c.getInt(4)));
            item.put("photo_uri", c.getString(5));
            item.put("description", c.getString(6));
            item.put("shop_name", c.getString(7));
            item.put("seller_phone", c.getString(8));
            item.put("city", c.getString(9));
            list.add(item);
        }
        c.close();
        return list;
    }

    public void addRequest(int targetUserId, String senderName, String senderPhone,
                           String itemType, String itemTitle, String message) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("target_user_id", targetUserId);
        cv.put("sender_name", senderName);
        cv.put("sender_phone", senderPhone);
        cv.put("item_type", itemType);
        cv.put("item_title", itemTitle);
        cv.put("message", message);
        db.insert("requests", null, cv);
    }

    public void ensureReviewsTable() {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            db.execSQL("CREATE TABLE IF NOT EXISTS reviews (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "target_user_id INTEGER NOT NULL, " +
                    "rating INTEGER NOT NULL, " +
                    "comment TEXT DEFAULT '', " +
                    "created_at TEXT DEFAULT '')");
        } catch (Exception ignored) {}
    }

    public void addReview(int targetUserId, int rating, String comment) {
        ensureReviewsTable();
        int safeRating = Math.max(1, Math.min(5, rating));
        String safeComment = comment == null ? "" : comment.trim();
        SQLiteDatabase db = this.getWritableDatabase();
        android.content.ContentValues cv = new android.content.ContentValues();
        cv.put("target_user_id", targetUserId);
        cv.put("rating", safeRating);
        cv.put("comment", safeComment);
        cv.put("created_at", String.valueOf(System.currentTimeMillis()));
        try {
            db.insert("reviews", null, cv);
        } catch (Exception ignored) {}
    }

    public double getAverageRatingForUser(int targetUserId) {
        ensureReviewsTable();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT AVG(rating) FROM reviews WHERE target_user_id=?",
                    new String[]{String.valueOf(targetUserId)});
            if (c != null && c.moveToFirst() && !c.isNull(0)) {
                return c.getDouble(0);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return 0.0;
    }

    public int getReviewCountForUser(int targetUserId) {
        ensureReviewsTable();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT COUNT(*) FROM reviews WHERE target_user_id=?",
                    new String[]{String.valueOf(targetUserId)});
            if (c != null && c.moveToFirst() && !c.isNull(0)) {
                return c.getInt(0);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return 0;
    }

    public void ensureShopFeaturedColumn() {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            db.execSQL("ALTER TABLE shops ADD COLUMN is_featured INTEGER DEFAULT 0");
        } catch (Exception ignored) {}
    }

    public boolean isShopFeatured(int userId) {
        ensureShopFeaturedColumn();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT is_featured FROM shops WHERE user_id=? LIMIT 1",
                    new String[]{String.valueOf(userId)});
            if (c != null && c.moveToFirst() && !c.isNull(0)) {
                return c.getInt(0) == 1;
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return false;
    }

    public void setShopFeatured(int userId, boolean featured) {
        ensureShopFeaturedColumn();
        SQLiteDatabase db = this.getWritableDatabase();
        android.content.ContentValues cv = new android.content.ContentValues();
        cv.put("is_featured", featured ? 1 : 0);
        try {
            db.update("shops", cv, "user_id=?", new String[]{String.valueOf(userId)});
        } catch (Exception ignored) {}
    }

    public java.util.List<java.util.Map<String, String>> getShopsSortedFeaturedFirst() {
        ensureShopFeaturedColumn();
        ensureReviewsTable();
        java.util.List<java.util.Map<String, String>> out = new java.util.ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM shops ORDER BY is_featured DESC, id DESC", null);
            if (c != null && c.moveToFirst()) {
                do {
                    java.util.Map<String, String> row = new java.util.HashMap<>();
                    for (int i = 0; i < c.getColumnCount(); i++) {
                        String col = c.getColumnName(i);
                        row.put(col, c.isNull(i) ? "" : c.getString(i));
                    }
                    int uid = 0;
                    try {
                        uid = Integer.parseInt(row.get("user_id"));
                    } catch (Exception ignored) {}
                    boolean feat = "1".equals(row.get("is_featured")) || "true".equalsIgnoreCase(row.get("is_featured"));
                    row.put("_featured", feat ? "1" : "0");
                    double avg = uid > 0 ? getAverageRatingForUser(uid) : 0.0;
                    int cnt = uid > 0 ? getReviewCountForUser(uid) : 0;
                    row.put("_rating_label", cnt > 0
                            ? String.format(java.util.Locale.getDefault(), "★ %.1f (%d avis)", avg, cnt)
                            : "");
                    out.add(row);
                } while (c.moveToNext());
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public int getRequestCountForUser(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT COUNT(*) FROM requests WHERE target_user_id=?",
                    new String[]{String.valueOf(userId)});
            if (c != null && c.moveToFirst() && !c.isNull(0)) {
                return c.getInt(0);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return 0;
    }

    private android.content.Context savedAppContext;

    public void attachContextForDeletes(android.content.Context ctx) {
        if (ctx != null) this.savedAppContext = ctx.getApplicationContext();
    }

    public void markItemLocallyDeleted(String key) {
        try {
            if (savedAppContext == null || key == null || key.trim().isEmpty()) return;
            android.content.SharedPreferences sp = savedAppContext.getSharedPreferences("biz_deleted_items", android.content.Context.MODE_PRIVATE);
            java.util.Set<String> set = new java.util.HashSet<>(sp.getStringSet("deleted_keys", new java.util.HashSet<String>()));
            set.add(key.trim());
            sp.edit().putStringSet("deleted_keys", set).apply();
        } catch (Exception ignored) {}
    }

    public boolean isItemLocallyDeleted(String key) {
        try {
            if (savedAppContext == null || key == null || key.trim().isEmpty()) return false;
            android.content.SharedPreferences sp = savedAppContext.getSharedPreferences("biz_deleted_items", android.content.Context.MODE_PRIVATE);
            java.util.Set<String> set = sp.getStringSet("deleted_keys", null);
            return set != null && set.contains(key.trim());
        } catch (Exception ignored) {
            return false;
        }
    }

    private void cleanProviderMap(java.util.Map<String, String> row) {
        if (row == null) return;
        String prov = row.get("provider_name");
        if (prov == null || prov.trim().isEmpty() || "null".equalsIgnoreCase(prov.trim())) {
            String fallback = row.get("owner_name");
            if (fallback == null || fallback.trim().isEmpty() || "null".equalsIgnoreCase(fallback.trim())) {
                fallback = row.get("seller_name");
            }
            if (fallback == null || fallback.trim().isEmpty() || "null".equalsIgnoreCase(fallback.trim())) {
                fallback = "Prestataire BizNiger";
            }
            row.put("provider_name", fallback.trim());
        }
    }

    public void purgeServicePermanently(String idOrTitle) {
        try {
            if (idOrTitle == null || idOrTitle.trim().isEmpty()) return;
            String raw = idOrTitle.trim();
            markItemLocallyDeleted("srv_" + raw);
            markItemLocallyDeleted("title_" + raw.toLowerCase(java.util.Locale.ROOT));
            SQLiteDatabase db = this.getWritableDatabase();
            db.delete("services", "id=? OR LOWER(TRIM(title))=LOWER(TRIM(?))", new String[]{raw, raw});
        } catch (Exception ignored) {}
    }

    public void purgeServiceEverywhere(String idVal, String titleVal) {
        try {
            if (idVal != null && !idVal.trim().isEmpty()) {
                markItemLocallyDeleted("srv_" + idVal.trim());
            }
            if (titleVal != null && !titleVal.trim().isEmpty()) {
                markItemLocallyDeleted("title_" + titleVal.trim().toLowerCase(java.util.Locale.ROOT));
            }
            SQLiteDatabase db = this.getWritableDatabase();
            if (idVal != null && !idVal.trim().isEmpty()) {
                db.delete("services", "CAST(id AS TEXT)=?", new String[]{idVal.trim()});
            }
            if (titleVal != null && !titleVal.trim().isEmpty()) {
                db.delete("services", "LOWER(TRIM(title))=LOWER(TRIM(?))", new String[]{titleVal.trim()});
            }
        } catch (Exception ignored) {}
    }

    public List<String> getRequestsForUser(int userId) {
        List<String> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT sender_name, sender_phone, item_type, item_title, message FROM requests WHERE target_user_id=? ORDER BY id DESC",
                new String[]{String.valueOf(userId)});
        while (c.moveToNext()) {
            list.add("[" + c.getString(2) + "] " + c.getString(3) + "\nDe : " + c.getString(0) + " (" + c.getString(1) + ") - " + c.getString(4));
        }
        c.close();
        return list;
    }

    public List<Map<String, String>> getUserOwnItems(int userId) {
        List<Map<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cs = db.rawQuery("SELECT id, title, price FROM services WHERE user_id=? ORDER BY id DESC",
                new String[]{String.valueOf(userId)});
        while (cs.moveToNext()) {
            Map<String, String> m = new HashMap<>();
            m.put("type", "service");
            m.put("id", String.valueOf(cs.getInt(0)));
            m.put("label", "[Service] " + cs.getString(1) + " - " + cs.getInt(2) + " FCFA");
            list.add(m);
        }
        cs.close();

        Cursor cp = db.rawQuery("SELECT id, name, price FROM products WHERE user_id=? ORDER BY id DESC",
                new String[]{String.valueOf(userId)});
        while (cp.moveToNext()) {
            Map<String, String> m = new HashMap<>();
            m.put("type", "product");
            m.put("id", String.valueOf(cp.getInt(0)));
            m.put("label", "[Produit] " + cp.getString(1) + " - " + cp.getInt(2) + " FCFA");
            list.add(m);
        }
        cp.close();
        return list;
    }

    public List<Map<String, String>> getAllUsers() {
        List<Map<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, name, phone, city, status FROM users ORDER BY id DESC", null);
        while (c.moveToNext()) {
            Map<String, String> u = new HashMap<>();
            u.put("id", String.valueOf(c.getInt(0)));
            u.put("name", c.getString(1));
            u.put("phone", c.getString(2));
            u.put("city", c.getString(3));
            u.put("status", c.getString(4));
            list.add(u);
        }
        c.close();
        return list;
    }

    public List<Map<String, String>> getAllCatalogAdmin() {
        List<Map<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cs = db.rawQuery("SELECT id, title, provider_name, price FROM services ORDER BY id DESC", null);
        while (cs.moveToNext()) {
            Map<String, String> m = new HashMap<>();
            m.put("type", "service");
            m.put("id", String.valueOf(cs.getInt(0)));
            m.put("label", "[Service] " + cs.getString(1) + " (" + cs.getInt(3) + " FCFA) - " + cs.getString(2));
            list.add(m);
        }
        cs.close();

        Cursor cp = db.rawQuery("SELECT id, name, shop_name, price FROM products ORDER BY id DESC", null);
        while (cp.moveToNext()) {
            Map<String, String> m = new HashMap<>();
            m.put("type", "product");
            m.put("id", String.valueOf(cp.getInt(0)));
            m.put("label", "[Produit] " + cp.getString(1) + " (" + cp.getInt(3) + " FCFA) - " + cp.getString(2));
            list.add(m);
        }
        cp.close();
        return list;
    }

    public int getServicesCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM services", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public int getProductsCount() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM products", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public void toggleUserStatus(int userId, String currentStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        String next = "ACTIVE".equals(currentStatus) ? "SUSPENDED" : "ACTIVE";
        ContentValues cv = new ContentValues();
        cv.put("status", next);
        db.update("users", cv, "id=?", new String[]{String.valueOf(userId)});
    }

    public void deleteUser(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("requests", "target_user_id=?", new String[]{String.valueOf(userId)});
        db.delete("products", "user_id=?", new String[]{String.valueOf(userId)});
        db.delete("services", "user_id=?", new String[]{String.valueOf(userId)});
        db.delete("shops", "user_id=?", new String[]{String.valueOf(userId)});
        db.delete("users", "id=?", new String[]{String.valueOf(userId)});
    }

    public void deleteShopByUserId(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        java.util.List<String> shopNames = new java.util.ArrayList<>();
        Cursor c = db.rawQuery("SELECT shop_name FROM shops WHERE user_id=?", new String[]{String.valueOf(userId)});
        while (c.moveToNext()) {
            String sn = c.getString(0);
            if (sn != null && !sn.trim().isEmpty()) {
                shopNames.add(sn.trim());
            }
        }
        c.close();

        Cursor cp = db.rawQuery("SELECT DISTINCT shop_name FROM products WHERE user_id=?", new String[]{String.valueOf(userId)});
        while (cp.moveToNext()) {
            String psn = cp.getString(0);
            if (psn != null && !psn.trim().isEmpty() && !shopNames.contains(psn.trim())) {
                shopNames.add(psn.trim());
            }
        }
        cp.close();

        db.delete("shops", "user_id=?", new String[]{String.valueOf(userId)});
        db.delete("products", "user_id=?", new String[]{String.valueOf(userId)});

        for (String name : shopNames) {
            db.delete("shops", "LOWER(TRIM(shop_name)) = LOWER(?)", new String[]{name});
            db.delete("products", "LOWER(TRIM(shop_name)) = LOWER(?)", new String[]{name});
        }
    }

    public void deleteService(int serviceId) {
        getWritableDatabase().delete("services", "id=?", new String[]{String.valueOf(serviceId)});
    }

    public void purgeShopAndProductByName(String shopName, String prodName) {
        SQLiteDatabase db = this.getWritableDatabase();
        if (shopName != null && !shopName.trim().isEmpty()) {
            db.delete("shops", "LOWER(TRIM(shop_name)) = LOWER(?)", new String[]{shopName.trim()});
            db.delete("products", "LOWER(TRIM(shop_name)) = LOWER(?)", new String[]{shopName.trim()});
        }
        if (prodName != null && !prodName.trim().isEmpty()) {
            db.delete("products", "LOWER(TRIM(name)) = LOWER(?)", new String[]{prodName.trim()});
        }
    }

    public void purgeDefinitiveTarget(String shopName, String itemTitle) {
        SQLiteDatabase db = this.getWritableDatabase();
        if (shopName != null && !shopName.trim().isEmpty()) {
            String s = shopName.trim();
            db.delete("shops", "LOWER(TRIM(shop_name)) LIKE LOWER(?)", new String[]{"%" + s + "%"});
            db.delete("products", "LOWER(TRIM(shop_name)) LIKE LOWER(?)", new String[]{"%" + s + "%"});
        }
        if (itemTitle != null && !itemTitle.trim().isEmpty()) {
            String t = itemTitle.trim();
            db.delete("products", "LOWER(TRIM(name)) LIKE LOWER(?)", new String[]{"%" + t + "%"});
            db.delete("services", "LOWER(TRIM(title)) LIKE LOWER(?)", new String[]{"%" + t + "%"});
        }
    }

    public void ensureRequestStatusColumn() {
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            db.execSQL("ALTER TABLE requests ADD COLUMN status TEXT DEFAULT 'En attente'");
        } catch (Exception ignored) {}
    }

    public java.util.List<java.util.Map<String, String>> getRequestRowsForUser(int userId) {
        ensureRequestStatusColumn();
        java.util.List<java.util.Map<String, String>> out = new java.util.ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        android.database.Cursor c = null;
        try {
            c = db.rawQuery("SELECT * FROM requests", null);
            if (c != null && c.moveToFirst()) {
                do {
                    java.util.Map<String, String> row = new java.util.HashMap<>();
                    for (int i = 0; i < c.getColumnCount(); i++) {
                        String colName = c.getColumnName(i);
                        row.put(colName, c.isNull(i) ? "" : c.getString(i));
                    }
                    String st = row.get("status");
                    if (st == null || st.trim().isEmpty()) st = "En attente";
                    row.put("status", st.trim());
                    String idVal = row.containsKey("id") ? row.get("id") : (row.size() > 0 ? row.get(c.getColumnName(0)) : "0");
                    row.put("_id", idVal);
                    StringBuilder summary = new StringBuilder();
                    summary.append("[").append(row.get("status")).append("] ");
                    for (String k : row.keySet()) {
                        if (!k.equals("_id") && !k.equals("id") && !k.equals("status") && !k.equals("user_id") && !k.equals("provider_id") && !k.equals("seller_id")) {
                            String v = row.get(k);
                            if (v != null && !v.trim().isEmpty()) {
                                if (summary.length() > 8) summary.append(" - ");
                                summary.append(v.trim());
                            }
                        }
                    }
                    if (summary.length() <= 8) {
                        summary.append("Demande #").append(idVal);
                    }
                    row.put("_summary", summary.toString());
                    out.add(row);
                } while (c.moveToNext());
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public void updateRequestStatus(int requestId, String newStatus) {
        ensureRequestStatusColumn();
        SQLiteDatabase db = this.getWritableDatabase();
        android.content.ContentValues cv = new android.content.ContentValues();
        cv.put("status", newStatus);
        try {
            db.update("requests", cv, "id = ?", new String[]{String.valueOf(requestId)});
        } catch (Exception ignored) {}
    }

    public void deleteProduct(int productId) {
        getWritableDatabase().delete("products", "id=?", new String[]{String.valueOf(productId)});
    }

    public boolean resetPasswordByPhone(String phone, String newPassword) {
        if (phone == null || newPassword == null) return false;
        String cleanNew = newPassword.trim();
        if (cleanNew.length() < 4) return false;
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return false;
        String suffix = digits.length() >= 8 ? digits.substring(digits.length() - 8) : digits;

        android.database.sqlite.SQLiteDatabase db = this.getWritableDatabase();
        android.content.ContentValues cv = new android.content.ContentValues();
        cv.put("password", cleanNew);

        int updated = db.update("users", cv, "phone = ? OR phone LIKE ?", new String[]{digits, "%" + suffix});
        return updated > 0;
    }

    private void ensureOrderReceiptsTable(android.database.sqlite.SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS order_receipts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "order_ref TEXT NOT NULL, " +
                "confirm_code TEXT NOT NULL, " +
                "item_title TEXT NOT NULL, " +
                "item_type TEXT NOT NULL, " +
                "quantity_note TEXT DEFAULT '', " +
                "price_fcfa TEXT DEFAULT '', " +
                "city TEXT DEFAULT '', " +
                "seller_name TEXT DEFAULT '', " +
                "status TEXT DEFAULT 'EN_ATTENTE', " +
                "created_at TEXT NOT NULL)");
    }

    public long saveOrderReceipt(
            String orderRef,
            String confirmCode,
            String itemTitle,
            String itemType,
            String quantityNote,
            String priceFcfa,
            String city,
            String sellerName
    ) {
        android.database.sqlite.SQLiteDatabase db = this.getWritableDatabase();
        ensureOrderReceiptsTable(db);
        android.content.ContentValues cv = new android.content.ContentValues();
        cv.put("order_ref", orderRef != null ? orderRef : "");
        cv.put("confirm_code", confirmCode != null ? confirmCode : "");
        cv.put("item_title", itemTitle != null ? itemTitle : "");
        cv.put("item_type", itemType != null ? itemType : "");
        cv.put("quantity_note", quantityNote != null ? quantityNote : "");
        cv.put("price_fcfa", priceFcfa != null ? priceFcfa : "");
        cv.put("city", city != null ? city : "");
        cv.put("seller_name", sellerName != null ? sellerName : "");
        cv.put("status", "EN_ATTENTE");
        String now = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.FRANCE)
                .format(new java.util.Date());
        cv.put("created_at", now);
        return db.insert("order_receipts", null, cv);
    }

    public java.util.List<java.util.Map<String, String>> getAllOrderReceipts() {
        java.util.List<java.util.Map<String, String>> list = new java.util.ArrayList<>();
        android.database.sqlite.SQLiteDatabase db = this.getReadableDatabase();
        ensureOrderReceiptsTable(db);
        android.database.Cursor c = db.rawQuery(
                "SELECT id, order_ref, confirm_code, item_title, item_type, quantity_note, price_fcfa, city, seller_name, status, created_at " +
                "FROM order_receipts ORDER BY id DESC", null);
        if (c != null) {
            while (c.moveToNext()) {
                java.util.Map<String, String> row = new java.util.HashMap<>();
                row.put("id", String.valueOf(c.getInt(0)));
                row.put("order_ref", c.getString(1));
                row.put("confirm_code", c.getString(2));
                row.put("item_title", c.getString(3));
                row.put("item_type", c.getString(4));
                row.put("quantity_note", c.getString(5));
                row.put("price_fcfa", c.getString(6));
                row.put("city", c.getString(7));
                row.put("seller_name", c.getString(8));
                row.put("status", c.getString(9));
                row.put("created_at", c.getString(10));
                list.add(row);
            }
            c.close();
        }
        return list;
    }

    public boolean verifyAndConfirmReceipt(String orderRef, String codeInput) {
        if (orderRef == null || codeInput == null) return false;
        String cleanRef = orderRef.trim();
        String cleanCode = codeInput.replaceAll("\s+", "").trim();
        android.database.sqlite.SQLiteDatabase db = this.getWritableDatabase();
        ensureOrderReceiptsTable(db);
        android.database.Cursor c = db.rawQuery(
                "SELECT id, confirm_code FROM order_receipts WHERE order_ref = ? LIMIT 1",
                new String[]{cleanRef});
        boolean match = false;
        int rowId = -1;
        if (c != null) {
            if (c.moveToFirst()) {
                rowId = c.getInt(0);
                String storedCode = c.getString(1) != null ? c.getString(1).replaceAll("\s+", "").trim() : "";
                match = !cleanCode.isEmpty() && cleanCode.equals(storedCode);
            }
            c.close();
        }
        if (match && rowId != -1) {
            android.content.ContentValues cv = new android.content.ContentValues();
            cv.put("status", "CONFIRME");
            db.update("order_receipts", cv, "id = ?", new String[]{String.valueOf(rowId)});
        }
        return match;
    }

    private void ensureShopLedgerTable(SQLiteDatabase db) {
        if (db != null) {
            db.execSQL("CREATE TABLE IF NOT EXISTS shop_ledger (id INTEGER PRIMARY KEY AUTOINCREMENT, entry_type TEXT, amount_fcfa INTEGER, note TEXT, created_at TEXT)");
        }
    }

    public long addShopLedgerEntry(String entryType, long amountFcfa, String note) {
        if (amountFcfa <= 0) return -1L;
        SQLiteDatabase wdb = getWritableDatabase();
        ensureShopLedgerTable(wdb);
        ContentValues cv = new ContentValues();
        cv.put("entry_type", "DEPENSE".equalsIgnoreCase(entryType) ? "DEPENSE" : "GAIN");
        cv.put("amount_fcfa", amountFcfa);
        cv.put("note", note != null ? note.trim() : "");
        cv.put("created_at", new java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault()).format(new java.util.Date()));
        return wdb.insert("shop_ledger", null, cv);
    }

    public boolean deleteShopLedgerEntry(long id) {
        SQLiteDatabase wdb = getWritableDatabase();
        return wdb.delete("shop_ledger", "id = ?", new String[]{String.valueOf(id)}) > 0;
    }

    public java.util.List<java.util.Map<String, String>> getShopLedgerEntries() {
        java.util.List<java.util.Map<String, String>> list = new java.util.ArrayList<>();
        SQLiteDatabase rdb = getReadableDatabase();
        ensureShopLedgerTable(rdb);
        Cursor c = null;
        try {
            c = rdb.rawQuery("SELECT id, entry_type, amount_fcfa, note, created_at FROM shop_ledger ORDER BY id DESC", null);
            while (c.moveToNext()) {
                java.util.Map<String, String> row = new java.util.HashMap<>();
                row.put("id", String.valueOf(c.getLong(0)));
                row.put("entry_type", c.getString(1));
                row.put("amount_fcfa", String.valueOf(c.getLong(2)));
                row.put("note", c.getString(3));
                row.put("created_at", c.getString(4));
                list.add(row);
            }
        } finally {
            if (c != null) c.close();
        }
        return list;
    }

    public void ensureShopSubscriptionsTable(SQLiteDatabase db) {
        if (db == null) return;
        db.execSQL("CREATE TABLE IF NOT EXISTS shop_subscriptions (" +
                "user_id INTEGER PRIMARY KEY, " +
                "trial_start_ms INTEGER NOT NULL, " +
                "trial_end_ms INTEGER NOT NULL, " +
                "premium_until_ms INTEGER DEFAULT 0, " +
                "plan_label TEXT DEFAULT 'ESSAI_30J', " +
                "updated_at TEXT)");
    }

    public java.util.Map<String, Object> getShopSubscriptionStatus(int userId) {
        java.util.Map<String, Object> res = new java.util.HashMap<>();
        long now = System.currentTimeMillis();
        long thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L;
        long trialStart = now;
        long trialEnd = now + thirtyDaysMs;
        long premiumUntil = 0L;
        String plan = "ESSAI_30J";
        try {
            SQLiteDatabase db = getWritableDatabase();
            ensureShopSubscriptionsTable(db);
            Cursor c = db.rawQuery(
                    "SELECT trial_start_ms, trial_end_ms, premium_until_ms, plan_label FROM shop_subscriptions WHERE user_id = ?",
                    new String[]{String.valueOf(userId)});
            if (c != null) {
                if (c.moveToFirst()) {
                    trialStart = c.getLong(0);
                    trialEnd = c.getLong(1);
                    premiumUntil = c.getLong(2);
                    String pl = c.getString(3);
                    if (pl != null && !pl.trim().isEmpty()) plan = pl;
                } else {
                    ContentValues cv = new ContentValues();
                    cv.put("user_id", userId);
                    cv.put("trial_start_ms", trialStart);
                    cv.put("trial_end_ms", trialEnd);
                    cv.put("premium_until_ms", 0L);
                    cv.put("plan_label", "ESSAI_30J");
                    cv.put("updated_at", String.valueOf(now));
                    db.insert("shop_subscriptions", null, cv);
                }
                c.close();
            }
        } catch (Exception ignored) {}

        boolean isPremiumActive = premiumUntil > now;
        boolean isTrialActive = trialEnd > now;
        boolean isActive = isPremiumActive || isTrialActive;
        long activeUntil = isPremiumActive ? premiumUntil : trialEnd;
        long diffMs = Math.max(0L, activeUntil - now);
        int daysLeft = (int) Math.ceil(diffMs / (double) (24L * 60L * 60L * 1000L));

        res.put("is_active", isActive);
        res.put("is_premium", isPremiumActive);
        res.put("is_trial", !isPremiumActive && isTrialActive);
        res.put("days_left", daysLeft);
        res.put("trial_end_ms", trialEnd);
        res.put("premium_until_ms", premiumUntil);
        res.put("plan_label", isPremiumActive ? "PREMIUM" : (isTrialActive ? "ESSAI_30J" : "EXPIRE"));
        return res;
    }

    public boolean activateShopPremiumDays(int userId, int days) {
        if (days <= 0) return false;
        try {
            SQLiteDatabase db = getWritableDatabase();
            ensureShopSubscriptionsTable(db);
            getShopSubscriptionStatus(userId);
            long now = System.currentTimeMillis();
            long currentUntil = now;
            Cursor c = db.rawQuery(
                    "SELECT premium_until_ms FROM shop_subscriptions WHERE user_id = ?",
                    new String[]{String.valueOf(userId)});
            if (c != null) {
                if (c.moveToFirst()) {
                    long existing = c.getLong(0);
                    if (existing > now) currentUntil = existing;
                }
                c.close();
            }
            long newUntil = currentUntil + (days * 24L * 60L * 60L * 1000L);
            ContentValues cv = new ContentValues();
            cv.put("premium_until_ms", newUntil);
            cv.put("plan_label", "PREMIUM");
            cv.put("updated_at", String.valueOf(now));
            int rows = db.update("shop_subscriptions", cv, "user_id = ?", new String[]{String.valueOf(userId)});
            return rows > 0;
        } catch (Exception e) {
            return false;
        }
    }

}
