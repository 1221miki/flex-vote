package com.asamen.felexvote.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.asamen.felexvote.R;
import com.asamen.felexvote.databinding.FragmentVoteSuccessBinding;

public class VoteSuccessFragment extends Fragment {
    private FragmentVoteSuccessBinding binding;
    private String receiptId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentVoteSuccessBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getArguments() != null) {
            receiptId = getArguments().getString("receiptId", "");
        }
        if (receiptId == null || receiptId.isEmpty()) {
            Toast.makeText(getContext(), "Receipt ID missing.", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigate(R.id.action_voteSuccessFragment_to_homeFragment);
            return;
        }
        // Populate UI using IDs from layout
        binding.txtTrackingId.setText(receiptId);
        binding.btnHome.setOnClickListener(v -> Navigation.findNavController(view)
                .navigate(R.id.action_voteSuccessFragment_to_homeFragment));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
