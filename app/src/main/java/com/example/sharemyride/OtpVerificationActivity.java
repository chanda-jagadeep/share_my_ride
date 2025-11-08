package com.example.sharemyride;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.chaos.view.PinView;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class OtpVerificationActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String verificationId;

    private PinView pinView;
    private Button buttonVerify;
    private ProgressBar progressBar;
    private TextView verificationPromptText, resendTimerText, resendOtpText;
    private CountDownTimer countDownTimer;

    private String name, email, phone, password;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        pinView = findViewById(R.id.otp_view);
        buttonVerify = findViewById(R.id.buttonVerify);
        progressBar = findViewById(R.id.progressBar);
        verificationPromptText = findViewById(R.id.verification_prompt_text);
        resendTimerText = findViewById(R.id.resend_timer_text);
        resendOtpText = findViewById(R.id.resend_otp_text);
        findViewById(R.id.back_button_otp).setOnClickListener(v -> finish());

        name = getIntent().getStringExtra("name");
        email = getIntent().getStringExtra("email");
        phone = getIntent().getStringExtra("phone");
        password = getIntent().getStringExtra("password");

        verificationPromptText.setText("An authentication code has been sent to\n" + phone);

        sendOtpToPhone(phone);
        startTimer();

        buttonVerify.setOnClickListener(v -> {
            String otp = pinView.getText().toString();
            if (otp.length() < 6) {
                Toast.makeText(this, "Please enter a valid OTP", Toast.LENGTH_SHORT).show();
                return;
            }
            progressBar.setVisibility(View.VISIBLE);
            buttonVerify.setEnabled(false);
            verifyOtp(otp);
        });

        resendOtpText.setOnClickListener(v -> {
            if (resendOtpText.getVisibility() == View.VISIBLE) {
                sendOtpToPhone(phone);
                startTimer();
            }
        });
    }

    private void startTimer() {
        resendOtpText.setVisibility(View.GONE);
        resendTimerText.setVisibility(View.VISIBLE);

        countDownTimer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                resendTimerText.setText(String.format(Locale.getDefault(), "Resend OTP in 00:%02d", millisUntilFinished / 1000));
            }

            @Override
            public void onFinish() {
                resendTimerText.setVisibility(View.GONE);
                resendOtpText.setVisibility(View.VISIBLE);
            }
        }.start();
    }

    private void sendOtpToPhone(String phoneNumber) {
        progressBar.setVisibility(View.VISIBLE);
        buttonVerify.setEnabled(false);

        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(mAuth)
                        .setPhoneNumber(phoneNumber)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(this)
                        .setCallbacks(mCallbacks)
                        .build();
        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private final PhoneAuthProvider.OnVerificationStateChangedCallbacks mCallbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                @Override
                public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                    String autoRetrievedOtp = credential.getSmsCode();
                    if (autoRetrievedOtp != null) {
                        pinView.setText(autoRetrievedOtp);
                        verifyOtp(autoRetrievedOtp);
                    }
                }

                @Override
                public void onVerificationFailed(@NonNull FirebaseException e) {
                    progressBar.setVisibility(View.GONE);
                    buttonVerify.setEnabled(true);
                    Toast.makeText(OtpVerificationActivity.this, "Verification failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    Log.e("OTP_VERIFICATION", "VerificationFailed", e);
                }

                @Override
                public void onCodeSent(@NonNull String s, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                    super.onCodeSent(s, token);
                    progressBar.setVisibility(View.GONE);
                    buttonVerify.setEnabled(true);
                    verificationId = s;
                    Toast.makeText(OtpVerificationActivity.this, "OTP Sent Successfully!", Toast.LENGTH_SHORT).show();
                }
            };

    private void verifyOtp(String otp) {
        if (verificationId == null || verificationId.isEmpty()) {
            Toast.makeText(this, "Verification error. Please try again.", Toast.LENGTH_SHORT).show();
            progressBar.setVisibility(View.GONE);
            buttonVerify.setEnabled(true);
            return;
        }
        PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, otp);
        createUserAndLinkPhone(credential);
    }

    private void createUserAndLinkPhone(PhoneAuthCredential credential) {
        progressBar.setVisibility(View.VISIBLE);
        buttonVerify.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = task.getResult().getUser();
                        if (user != null) {
                            user.linkWithCredential(credential)
                                    .addOnCompleteListener(linkTask -> {
                                        if (linkTask.isSuccessful()) {
                                            saveUserDataAndNavigate(user);
                                        } else {
                                            progressBar.setVisibility(View.GONE);
                                            buttonVerify.setEnabled(true);
                                            Toast.makeText(this, "Phone verification failed: " + linkTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                                        }
                                    });
                        }
                    } else {
                        progressBar.setVisibility(View.GONE);
                        buttonVerify.setEnabled(true);
                        Toast.makeText(OtpVerificationActivity.this, "Account creation failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserDataAndNavigate(FirebaseUser firebaseUser) {
        Map<String, Object> user = new HashMap<>();
        user.put("name", name);
        user.put("email", email);
        user.put("phone", phone);

        db.collection("users").document(firebaseUser.getUid())
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(OtpVerificationActivity.this, "Registration successful!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(OtpVerificationActivity.this, HomeScreenActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    buttonVerify.setEnabled(true);
                    Toast.makeText(OtpVerificationActivity.this, "Error saving user data.", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}