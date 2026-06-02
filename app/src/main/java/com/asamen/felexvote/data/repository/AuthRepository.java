package com.asamen.felexvote.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.asamen.felexvote.data.model.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AuthRepository {

    private static final String USERS_COLLECTION = "users";

    private final FirebaseAuth      auth;
    private final FirebaseFirestore db;

    public AuthRepository() {
        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();
    }

    public FirebaseUser getCurrentFirebaseUser() {
        return auth.getCurrentUser();
    }

    /** Register a new user: creates Firebase Auth account then stores profile in Firestore */
    public LiveData<Result<User>> register(String email, String password, User userProfile) {
        MutableLiveData<Result<User>> result = new MutableLiveData<>();
        
        // 1. Create the Firebase Auth account first
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener(authResult -> {
                String uid = authResult.getUser().getUid();
                userProfile.setUserId(uid);

                // 2. Now that we are authenticated, check for duplicates in Firestore
                // This prevents PERMISSION_DENIED because request.auth is now NOT null
                db.collection(USERS_COLLECTION)
                    .whereEqualTo("nationalId", userProfile.getNationalId())
                    .get()
                    .addOnSuccessListener(idDocs -> {
                        if (idDocs != null && !idDocs.isEmpty()) {
                            cleanupAndError(authResult.getUser(), "A user with this National ID is already registered.", result);
                        } else {
                            db.collection(USERS_COLLECTION)
                                .whereEqualTo("phone", userProfile.getPhone())
                                .get()
                                .addOnSuccessListener(phoneDocs -> {
                                    if (phoneDocs != null && !phoneDocs.isEmpty()) {
                                        cleanupAndError(authResult.getUser(), "A user with this Phone Number is already registered.", result);
                                    } else {
                                        // 3. No duplicates found, save the profile.
                                        // Use an explicit Map instead of .set(POJO) to guarantee
                                        // every required field is written and matches the
                                        // Firestore security rule hasAll() check exactly.
                                        Map<String, Object> userData = new HashMap<>();
                                        userData.put("userId",     uid);
                                        userData.put("fullName",   userProfile.getFullName());
                                        userData.put("nationalId", userProfile.getNationalId());
                                        userData.put("phone",      userProfile.getPhone());
                                        userData.put("email",      userProfile.getEmail());
                                        userData.put("regionId",   userProfile.getRegionId());
                                        userData.put("regionName", userProfile.getRegionName());
                                        userData.put("role",       userProfile.getRole());
                                        userData.put("status",     userProfile.getStatus());

                                        db.collection(USERS_COLLECTION).document(uid)
                                            .set(userData)
                                            .addOnSuccessListener(v -> result.setValue(Result.success(userProfile)))
                                            .addOnFailureListener(e -> result.setValue(Result.error("Firestore write failed: " + e.getMessage())));
                                    }
                                })
                                .addOnFailureListener(e -> result.setValue(Result.error("Verification failed: " + e.getMessage())));
                        }
                    })
                    .addOnFailureListener(e -> result.setValue(Result.error("Verification failed: " + e.getMessage())));
            })
            .addOnFailureListener(e -> result.setValue(Result.error(e.getMessage())));
        return result;
    }

    private void cleanupAndError(FirebaseUser user, String message, MutableLiveData<Result<User>> result) {
        // If duplicate found, delete the newly created Auth account to keep things clean
        user.delete();
        result.setValue(Result.error(message));
    }

    /** Login with email/password */
    public LiveData<Result<User>> login(String email, String password) {
        MutableLiveData<Result<User>> result = new MutableLiveData<>();
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener(authResult -> {
                String uid = authResult.getUser().getUid();
                fetchUserProfile(uid, result);
            })
            .addOnFailureListener(e -> result.setValue(Result.error(e.getMessage())));
        return result;
    }

    /** Fetch user profile from Firestore by UID */
    public LiveData<Result<User>> fetchCurrentUserProfile() {
        MutableLiveData<Result<User>> result = new MutableLiveData<>();
        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null) {
            result.setValue(Result.error("Not logged in"));
            return result;
        }
        fetchUserProfile(firebaseUser.getUid(), result);
        return result;
    }

    private void fetchUserProfile(String uid, MutableLiveData<Result<User>> result) {
        db.collection(USERS_COLLECTION).document(uid).get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    User user = doc.toObject(User.class);
                    result.setValue(Result.success(user));
                } else {
                    result.setValue(Result.error("User profile not found"));
                }
            })
            .addOnFailureListener(e -> result.setValue(Result.error(e.getMessage())));
    }

    public LiveData<Result<Void>> updateUserProfile(User user) {
        MutableLiveData<Result<Void>> result = new MutableLiveData<>();
        db.collection(USERS_COLLECTION).document(user.getUserId())
            .set(user)
            .addOnSuccessListener(v -> result.setValue(Result.success(null)))
            .addOnFailureListener(e -> result.setValue(Result.error(e.getMessage())));
        return result;
    }

    public LiveData<Result<Boolean>> checkUserExists(String nationalId, String phone) {
        MutableLiveData<Result<Boolean>> result = new MutableLiveData<>();
        db.collection(USERS_COLLECTION)
            .whereEqualTo("nationalId", nationalId)
            .get()
            .addOnSuccessListener(docs -> {
                if (docs != null && !docs.isEmpty()) {
                    result.setValue(Result.success(true));
                } else {
                    db.collection(USERS_COLLECTION)
                        .whereEqualTo("phone", phone)
                        .get()
                        .addOnSuccessListener(docs2 -> {
                            result.setValue(Result.success(docs2 != null && !docs2.isEmpty()));
                        })
                        .addOnFailureListener(e -> result.setValue(Result.error(e.getMessage())));
                }
            })
            .addOnFailureListener(e -> result.setValue(Result.error(e.getMessage())));
        return result;
    }

    public void logout() {
        auth.signOut();
    }

    public boolean isLoggedIn() {
        return auth.getCurrentUser() != null;
    }
}
