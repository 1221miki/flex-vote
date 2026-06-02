package com.asamen.felexvote.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.asamen.felexvote.R;
import com.asamen.felexvote.databinding.FragmentLanguageSelectionBinding;

public class LanguageSelectionFragment extends Fragment {

    private FragmentLanguageSelectionBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLanguageSelectionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnLangEnglish.setOnClickListener(v -> setLocaleAndNavigate("en"));
        binding.btnLangAmharic.setOnClickListener(v -> setLocaleAndNavigate("am"));
        binding.btnLangOromo.setOnClickListener(v -> setLocaleAndNavigate("om"));
        binding.btnLangTigrinya.setOnClickListener(v -> setLocaleAndNavigate("en")); // Fallback to English
        binding.btnLangSomali.setOnClickListener(v -> setLocaleAndNavigate("en"));   // Fallback to English
    }

    private void setLocaleAndNavigate(String langCode) {
        if (!isAdded()) return;

        // Save language setting to SharedPreferences matching MainActivity
        requireContext().getSharedPreferences("Settings", android.content.Context.MODE_PRIVATE)
                .edit()
                .putString("My_Lang", langCode)
                .apply();

        // Update active configuration of the app dynamically
        java.util.Locale locale = new java.util.Locale(langCode);
        java.util.Locale.setDefault(locale);
        android.content.res.Resources resources = requireActivity().getResources();
        android.content.res.Configuration configuration = resources.getConfiguration();
        configuration.setLocale(locale);
        resources.updateConfiguration(configuration, resources.getDisplayMetrics());

        // Navigate forward to Login
        try {
            Navigation.findNavController(requireView()).navigate(R.id.action_languageSelectionFragment_to_loginFragment);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
