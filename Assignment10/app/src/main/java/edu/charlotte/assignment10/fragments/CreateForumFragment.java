package edu.charlotte.assignment10.fragments;

import android.content.Context;
import android.os.Bundle;
import androidx.appcompat.app.AlertDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

import edu.charlotte.assignment10.databinding.FragmentCreateForumBinding;

public class CreateForumFragment extends Fragment {
    public CreateForumFragment() {
        // Required empty public constructor
    }

    FragmentCreateForumBinding binding;
    FirebaseFirestore db;
    FirebaseAuth mAuth;
    FirebaseUser currentUser;
    String currentUserName = "Unknown";

    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_FORUMS = "forums";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCreateForumBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() != null) {
            getActivity().setTitle("New Forum");
        }

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        loadCurrentUserName();

        binding.buttonBack.setOnClickListener(v -> mListener.cancelCreateForum());
        binding.buttonCancel.setOnClickListener(v -> mListener.cancelCreateForum());
        binding.buttonSubmit.setOnClickListener(v -> createForum());
    }

    private void loadCurrentUserName() {
        if (currentUser == null) {
            return;
        }

        String fallback = currentUser.getEmail();
        if (fallback != null && !fallback.isEmpty()) {
            currentUserName = fallback;
        }

        db.collection(COLLECTION_USERS)
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        if (name != null && !name.isEmpty()) {
                            currentUserName = name;
                        }
                    }
                });
    }

    private void createForum() {
        if (currentUser == null) {
            showToast("Please login again.");
            return;
        }

        String title = binding.editTextForumTitle.getText().toString().trim();
        String description = binding.editTextForumDescription.getText().toString().trim();

        if (title.isEmpty()) {
            showErrorDialog("Missing Field", "Forum title is required.");
            return;
        }

        if (description.isEmpty()) {
            showErrorDialog("Missing Field", "Forum description is required.");
            return;
        }

        Map<String, Object> forumDoc = new HashMap<>();
        forumDoc.put("title", title);
        forumDoc.put("text", description);
        forumDoc.put("createdBy", currentUser.getUid());
        forumDoc.put("createdByName", currentUserName);
        forumDoc.put("createdAt", FieldValue.serverTimestamp());
        forumDoc.put("likedBy", new HashMap<String, Boolean>());

        db.collection(COLLECTION_FORUMS)
                .add(forumDoc)
                .addOnSuccessListener(unused -> mListener.forumCreated())
                .addOnFailureListener(e -> showErrorDialog("Create Forum Failed", e.getMessage()));
    }

    private void showErrorDialog(String title, String message) {
        new AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    CreateForumListener mListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        mListener = (CreateForumListener) context;
    }

    public interface CreateForumListener {
        void cancelCreateForum();
        void forumCreated();
    }
}