package com.bizniger.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import java.util.Map;

public class RegisterActivity extends Activity {

    private static final int PICK_AVATAR_CODE = 101;

    private DatabaseHelper db;
    private ImageView ivAvatar;
    private EditText etName, etPhone, etAddress, etBio, etPassword;
    private Spinner spinnerCity;
    private Button btnPickAvatar, btnSubmit, btnBack;
    private String selectedAvatarUri = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = new DatabaseHelper(this);
        ivAvatar = findViewById(R.id.ivRegAvatar);
        etName = findViewById(R.id.etRegFullName);
        etPhone = findViewById(R.id.etRegPhone);
        spinnerCity = findViewById(R.id.spinnerRegCity);
        etAddress = findViewById(R.id.etRegAddress);
        etBio = findViewById(R.id.etRegBio);
        etPassword = findViewById(R.id.etRegPassword);
        btnPickAvatar = findViewById(R.id.btnPickRegAvatar);
        btnSubmit = findViewById(R.id.btnRegisterSubmit);
        btnBack = findViewById(R.id.btnBackToLogin);

        spinnerCity.setAdapter(ArrayAdapter.createFromResource(
                this, R.array.cities_select, android.R.layout.simple_spinner_dropdown_item));

        btnBack.setOnClickListener(v -> finish());

        btnPickAvatar.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_AVATAR_CODE);
        });

        btnSubmit.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            String city = spinnerCity.getSelectedItem().toString();
            String address = etAddress.getText().toString().trim();
            String bio = etBio.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();

            if (name.isEmpty() || phone.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Remplissez le nom, le téléphone et le mot de passe", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean ok = db.registerUser(name, phone, city, address, bio, selectedAvatarUri, pass);
            if (!ok) {
                Toast.makeText(this, "Ce numéro de téléphone est déjà utilisé", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, String> user = db.loginUser(phone, pass);
            if (user != null) {
                SharedPreferences prefs = getSharedPreferences("bizniger_session", MODE_PRIVATE);
                prefs.edit().putInt("user_id", Integer.parseInt(user.get("id"))).apply();
                Toast.makeText(this, "Inscription réussie ! Bienvenue sur BizNiger", Toast.LENGTH_SHORT).show();
                Intent main = new Intent(RegisterActivity.this, MainActivity.class);
                main.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(main);
                finish();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_AVATAR_CODE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            selectedAvatarUri = uri.toString();
            ivAvatar.setImageURI(uri);
        }
    }
}
