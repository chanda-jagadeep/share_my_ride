package com.example.sharemyride;

import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.Map;

public class HomeViewModel extends ViewModel {

    private final MutableLiveData<String> userName = new MutableLiveData<>();
    private final MutableLiveData<String> userEmail = new MutableLiveData<>();
    private final MutableLiveData<String> profileImageUrl = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Object>> savedLocations = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public LiveData<String> getUserName() { return userName; }
    public LiveData<String> getUserEmail() { return userEmail; }
    public LiveData<String> getProfileImageUrl() { return profileImageUrl; }
    public LiveData<Map<String, Object>> getSavedLocations() { return savedLocations; }
    public LiveData<String> getErrorMessage() { return errorMessage; }

    public void loadUserData() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            errorMessage.postValue("User not logged in.");
            return;
        }

        userEmail.postValue(currentUser.getEmail());

        FirebaseFirestore.getInstance().collection("users").document(currentUser.getUid()).get()
                .addOnSuccessListener(document -> {
                    if (document != null && document.exists()) {
                        userName.postValue(document.getString("name"));
                        profileImageUrl.postValue(document.getString("profileImageUrl"));
                        if (document.contains("savedLocations")) {
                            savedLocations.postValue((Map<String, Object>) document.get("savedLocations"));
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    errorMessage.postValue("Failed to load user data.");
                    Log.e("ViewModel", "Error loading user data", e);
                });
    }
}