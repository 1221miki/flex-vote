package com.asamen.felexvote.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.asamen.felexvote.R;
import com.asamen.felexvote.data.repository.Result;
import com.asamen.felexvote.databinding.FragmentVoteConfirmationBinding;
import com.asamen.felexvote.ui.viewmodel.VotingViewModel;

import java.nio.charset.StandardCharsets;

public class VoteConfirmationFragment extends Fragment {

    private FragmentVoteConfirmationBinding binding;
    private VotingViewModel votingViewModel;

    // Arguments passed from VotingFragment
    private String candidateId;
    private String candidateName;
    private String electionId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentVoteConfirmationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        votingViewModel = new ViewModelProvider(this).get(VotingViewModel.class);

        // Read nav args
        if (getArguments() != null) {
            candidateId   = getArguments().getString("candidateId",   "");
            candidateName = getArguments().getString("candidateName", "Unknown Candidate");
            electionId    = getArguments().getString("electionId",    "");
        }

        binding.txtMessage.setText(
                "You are about to vote for " + candidateName +
                ".\n\nThis action is final and cannot be undone. " +
                "Your vote is anonymous and securely recorded."
        );

        binding.btnConfirm.setOnClickListener(v -> submitVote(view));
        binding.btnCancel.setOnClickListener(v -> Navigation.findNavController(view).navigateUp());
    }

    private void submitVote(View view) {
        if (candidateId.isEmpty() || electionId.isEmpty()) {
            Toast.makeText(getContext(), "Invalid vote data. Please go back and try again.", Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        votingViewModel.castVote(candidateId, electionId).observe(getViewLifecycleOwner(), result -> {
            if (!isAdded()) return;
            setLoading(false);
            if (result.getStatus() == Result.Status.SUCCESS) {
                String receiptId = generateReceipt(candidateId, electionId);
                Bundle args = new Bundle();
                args.putString("receiptId", receiptId);
                Navigation.findNavController(view)
                        .navigate(R.id.action_voteConfirmationFragment_to_voteSuccessFragment, args);
            } else {
                Toast.makeText(getContext(), "Failed: " + result.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private String generateReceipt(String candidateId, String electionId) {
        try {
            String data = candidateId + "_" + electionId + "_" + System.currentTimeMillis();
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return "VOTE-" + hex.toString().substring(0, 12).toUpperCase();
        } catch (Exception e) {
            return "VOTE-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
    }

    private void setLoading(boolean loading) {
        binding.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnConfirm.setEnabled(!loading);
        binding.btnCancel.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
