package com.asamen.felexvote.ui.fragment;

import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.asamen.felexvote.R;
import com.asamen.felexvote.data.model.User;
import com.asamen.felexvote.data.repository.Result;
import com.asamen.felexvote.databinding.FragmentRegisterBinding;
import com.asamen.felexvote.ui.viewmodel.AuthViewModel;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private AuthViewModel authViewModel;
    private String[] regions;
    private final String[] roles = {"Voter", "Election Officer"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Load regions string array
        regions = getResources().getStringArray(R.array.ethiopian_regions);

        // Setup dropdown adapters
        ArrayAdapter<String> regionAdapter = new ArrayAdapter<>(requireContext(),
                R.layout.item_dropdown, regions);
        binding.spinnerRegion.setAdapter(regionAdapter);

        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(requireContext(),
                R.layout.item_dropdown, roles);
        binding.spinnerRole.setAdapter(roleAdapter);

        binding.btnRegister.setOnClickListener(v -> performRegistration(view));
        binding.btnGotoLogin.setOnClickListener(v -> 
            Navigation.findNavController(view).navigate(R.id.action_registerFragment_to_loginFragment)
        );
    }

    private void performRegistration(View view) {
        String name = binding.editName.getText().toString().trim();
        String nationalId = binding.editNationalId.getText().toString().trim();
        String phone = binding.editPhone.getText().toString().trim();
        String email = binding.editRegisterEmail.getText().toString().trim();
        String regionName = binding.spinnerRegion.getText().toString().trim();
        String roleSelection = binding.spinnerRole.getText().toString().trim();
        String password = binding.editRegisterPassword.getText().toString().trim();

        // Validations
        if (name.isEmpty() || name.length() < 3 || !name.matches("^[a-zA-Z\\s]+$")) {
            binding.layoutName.setError("Full name must be at least 3 letters (A-Z only)");
            return;
        } else {
            binding.layoutName.setError(null);
        }

        if (!nationalId.matches("^\\d{12}$")) {
            binding.layoutNationalId.setError("National ID must be exactly 12 digits");
            return;
        } else {
            binding.layoutNationalId.setError(null);
        }

        if (!phone.matches("^(\\+251|0)[97]\\d{8}$")) {
            binding.layoutPhone.setError("Phone must be Ethiopian format (e.g. 09xxxxxxxx or +2519xxxxxxxx)");
            return;
        } else {
            binding.layoutPhone.setError(null);
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.layoutRegisterEmail.setError("Please enter a valid email address");
            return;
        } else {
            binding.layoutRegisterEmail.setError(null);
        }

        if (regionName.isEmpty()) {
            binding.layoutRegion.setError("Please select a region");
            return;
        } else {
            binding.layoutRegion.setError(null);
        }

        if (roleSelection.isEmpty()) {
            binding.layoutRole.setError("Please select a registration role");
            return;
        } else {
            binding.layoutRole.setError(null);
        }

        boolean hasUppercase = password.matches(".*[A-Z].*");
        boolean hasLowercase = password.matches(".*[a-z].*");
        boolean hasDigit = password.matches(".*\\d.*");
        boolean hasSpecial = password.matches(".*[@#$%^&+=!].*");

        if (password.length() < 8 || !hasUppercase || !hasLowercase || !hasDigit || !hasSpecial) {
            binding.layoutRegisterPassword.setError("Password must be at least 8 characters, contain Uppercase, Lowercase, Number, and Special character (@#$%^&+=!)");
            return;
        } else {
            binding.layoutRegisterPassword.setError(null);
        }

        // Map selections
        String regionId = regionName.toLowerCase().replace(" ", "_").replace("-", "_");
        String role = User.ROLE_VOTER;
        if ("Election Officer".equals(roleSelection)) {
            role = User.ROLE_OFFICER;
        }

        User profile = new User(name, nationalId, phone, email, regionId, regionName, role);

        setLoading(true);
        
        // The repository now handles the duplicate check internally after Auth account creation
        // This ensures request.auth != null when querying Firestore, avoiding Permission Denied.
        authViewModel.register(email, password, profile).observe(getViewLifecycleOwner(), result -> {
            setLoading(false);
            if (result.getStatus() == Result.Status.SUCCESS) {
                Toast.makeText(getContext(), "Registration successful! Verification pending.", Toast.LENGTH_LONG).show();
                Navigation.findNavController(view).navigate(R.id.action_registerFragment_to_loginFragment);
            } else {
                String errorMsg = result.getMessage();
                if (errorMsg == null) errorMsg = "Unknown error occurred";

                if (errorMsg.contains("National ID") || errorMsg.contains("Phone Number")) {
                    showDuplicateDialog(errorMsg);
                } else if (errorMsg.contains("email address is already in use")) {
                    showEmailInUseDialog(email);
                } else {
                    Toast.makeText(getContext(), "Registration failed: " + errorMsg, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void showEmailInUseDialog(String email) {
        new android.app.AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Account Already Exists")
                .setMessage("The email \"" + email + "\" is already registered in our system.\n\nIf this is your account, please try logging in instead. If you forgot your password, use the reset option.")
                .setPositiveButton("Go to Login", (d, w) -> {
                    Navigation.findNavController(requireView()).navigate(R.id.action_registerFragment_to_loginFragment);
                })
                .setNegativeButton("Change Email", null)
                .show();
    }

    private void showDuplicateDialog(String message) {
        new android.app.AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Duplicate Registration Blocked")
                .setMessage(message + "\n\nTo ensure democratic fairness and prevent double-voting, multiple accounts under the same identity are strictly prohibited.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void setLoading(boolean isLoading) {
        binding.progressLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!isLoading);
        binding.btnGotoLogin.setEnabled(!isLoading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
