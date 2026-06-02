package com.asamen.felexvote.ui.fragment;

import android.app.AlertDialog;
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
import androidx.recyclerview.widget.GridLayoutManager;

import com.asamen.felexvote.R;
import com.asamen.felexvote.data.model.Candidate;
import com.asamen.felexvote.data.model.Election;
import com.asamen.felexvote.data.repository.Result;
import com.asamen.felexvote.databinding.FragmentVotingBinding;
import com.asamen.felexvote.ui.adapter.CandidateAdapter;
import com.asamen.felexvote.ui.viewmodel.ElectionViewModel;
import com.asamen.felexvote.ui.viewmodel.VotingViewModel;

import androidx.biometric.BiometricPrompt;
import androidx.biometric.BiometricManager;
import androidx.core.content.ContextCompat;
import java.util.concurrent.Executor;

public class VotingFragment extends Fragment {

    private FragmentVotingBinding binding;
    private ElectionViewModel electionViewModel;
    private VotingViewModel votingViewModel;
    private CandidateAdapter adapter;
    private Election activeElection;
    private Candidate selectedCandidate;


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentVotingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        electionViewModel = new ViewModelProvider(this).get(ElectionViewModel.class);
        votingViewModel = new ViewModelProvider(this).get(VotingViewModel.class);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(view).navigateUp());
        binding.btnSubmitVote.setOnClickListener(v -> confirmAndCastVote(view));

        setupRecyclerView();
        loadVotingDetails();
    }

    private void setupRecyclerView() {
        adapter = new CandidateAdapter(candidate -> {
            selectedCandidate = candidate;
            binding.btnSubmitVote.setEnabled(true);
        }, true);
        binding.recyclerVotingCandidates.setLayoutManager(new GridLayoutManager(getContext(), 2));
        binding.recyclerVotingCandidates.setAdapter(adapter);
    }

    private void loadVotingDetails() {
        setLoading(true);
        electionViewModel.getActiveElections().observe(getViewLifecycleOwner(), electionResult -> {
            if (electionResult.getStatus() == Result.Status.SUCCESS
                    && electionResult.getData() != null
                    && !electionResult.getData().isEmpty()) {
                activeElection = electionResult.getData().get(0);
                binding.txtVotingElectionName.setText("Election: " + activeElection.getElectionName());
                binding.layoutNoActiveElection.setVisibility(View.GONE);
                loadCandidates();
            } else {
                setLoading(false);
                binding.layoutNoActiveElection.setVisibility(View.VISIBLE);
            }
        });
    }

    private void loadCandidates() {
        if (activeElection == null) {
            setLoading(false);
            return;
        }

        electionViewModel.getCandidates(activeElection.getElectionId()).observe(getViewLifecycleOwner(), candidatesResult -> {
            if (!isAdded()) return;
            setLoading(false);
            if (candidatesResult.getStatus() == Result.Status.SUCCESS) {
                if (candidatesResult.getData() != null && !candidatesResult.getData().isEmpty()) {
                    adapter.setCandidates(candidatesResult.getData());
                    binding.layoutNoActiveElection.setVisibility(View.GONE);
                } else {
                    binding.layoutNoActiveElection.setVisibility(View.VISIBLE);
                    // Show helpful message when election has no candidates yet
                    android.widget.TextView tv = binding.layoutNoActiveElection.findViewById(
                            com.asamen.felexvote.R.id.txt_no_candidates_message);
                    if (tv != null) tv.setText("No candidates have been added to this election yet.\nPlease check back soon.");
                }
            } else {
                Toast.makeText(getContext(), "Failed to load candidates: " + candidatesResult.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmAndCastVote(View view) {
        if (selectedCandidate == null || activeElection == null) return;

        // Navigate to dedicated confirmation screen
        Bundle args = new Bundle();
        args.putString("candidateId",   selectedCandidate.getCandidateId());
        args.putString("candidateName", selectedCandidate.getCandidateName());
        args.putString("electionId",    activeElection.getElectionId());
        try {
            Navigation.findNavController(view)
                    .navigate(R.id.action_votingFragment_to_voteConfirmationFragment, args);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setLoading(boolean isLoading) {
        binding.progressLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        binding.btnSubmitVote.setEnabled(!isLoading && selectedCandidate != null);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
