package com.example.landlink.activities;import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.landlink.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class RegisterActivity extends AppCompatActivity {

    private EditText etFullName, etEmail, etPhone, etPassword;
    private Button btnRegister;
    private TextView tvLogin;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    // --- EMAIL GATEWAY CONFIGURATION ---
    private final String SENDER_EMAIL = "princenyxz@gmail.com";
    private final String SENDER_PASSWORD = "klrf vzmh kgmm aonq"; // Your App Password

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);

        btnRegister.setOnClickListener(v -> registerUser());

        tvLogin.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void registerUser() {
        final String fullName = etFullName.getText().toString().trim();
        final String email = etEmail.getText().toString().trim();
        final String phone = etPhone.getText().toString().trim();
        final String password = etPassword.getText().toString().trim();

        if (fullName.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        // Generate a random 6-digit code
        String randomOtp = String.valueOf((int) (Math.random() * 900000) + 100000);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            saveUserToFirestore(user.getUid(), fullName, email, phone, randomOtp);
                        }
                    } else {
                        String error = task.getException() != null ? task.getException().getMessage() : "Unknown error";
                        Toast.makeText(this, "Registration Failed: " + error, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToFirestore(String userId, String name, String email, String phone, String otpCode) {
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("full_name", name);
        userMap.put("email", email);
        userMap.put("phone", phone);
        userMap.put("role", "buyer");
        userMap.put("otp_code", otpCode);
        userMap.put("is_verified", false);

        db.collection("users").document(userId)
                .set(userMap)
                .addOnSuccessListener(aVoid -> {
                    // 1. Send the actual email in background
                    sendOtpEmail(email, name, otpCode);

                    // 2. Navigate to Verification Screen
                    Intent intent = new Intent(RegisterActivity.this, VerifyOtpActivity.class);
                    intent.putExtra("OTP_CODE", otpCode);
                    intent.putExtra("USER_EMAIL", email);
                    startActivity(intent);

                    Toast.makeText(RegisterActivity.this, "OTP sent to " + email, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Database Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void sendOtpEmail(String recipientEmail, String userName, String otpCode) {
        new Thread(() -> {
            try {
                // SMTP Properties for Gmail
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");

                // Create Session
                Session session = Session.getInstance(props, new javax.mail.Authenticator() {
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD);
                    }
                });

                // Compose Email
                Message message = new MimeMessage(session);
                message.setFrom(new InternetAddress(SENDER_EMAIL, "LandLink Admin"));
                message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail));
                message.setSubject("Verify Your LandLink Account");

                String emailContent = "Hello " + userName + ",\n\n" +
                        "Thank you for registering with LandLink. Please use the following 6-digit code to verify your account:\n\n" +
                        "Verification Code: " + otpCode + "\n\n" +
                        "If you did not request this code, please ignore this email.\n\n" +
                        "Best Regards,\nLandLink Team";

                message.setText(emailContent);

                // Send Email
                Transport.send(message);
                Log.d("MAIL_STATUS", "Email successfully sent to " + recipientEmail);

            } catch (Exception e) {
                Log.e("MAIL_STATUS", "Error sending email: " + e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }
}