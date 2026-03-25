package edu.charlotte.assignment10.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import edu.charlotte.assignment10.Forum;
import edu.charlotte.assignment10.ForumComment;
import edu.charlotte.assignment10.databinding.CommentRowItemBinding;
import edu.charlotte.assignment10.databinding.FragmentForumBinding;

public class ForumFragment extends Fragment {
    private static final String COLLECTION_FORUMS = "forums";
    private static final String COLLECTION_COMMENTS = "comments";
    private static final String COLLECTION_USERS = "users";

    private static final String ARG_ID = "ARG_ID";
    private static final String ARG_TITLE = "ARG_TITLE";
    private static final String ARG_TEXT = "ARG_TEXT";
    private static final String ARG_CREATED_BY_NAME = "ARG_CREATED_BY_NAME";

    public ForumFragment() {
        // Required empty public constructor
    }

    public static ForumFragment newInstance(Forum forum) {
        ForumFragment fragment = new ForumFragment();
        Bundle args = new Bundle();
        args.putString(ARG_ID, forum.getId());
        args.putString(ARG_TITLE, forum.getTitle());
        args.putString(ARG_TEXT, forum.getText());
        args.putString(ARG_CREATED_BY_NAME, forum.getCreatedByName());
        fragment.setArguments(args);
        return fragment;
    }

    FragmentForumBinding binding;
    FirebaseFirestore db;
    FirebaseAuth mAuth;
    FirebaseUser currentUser;
    String currentUserName = "Unknown";
    String forumId;
    CommentsAdapter adapter;
    ListenerRegistration commentsListener;
    final List<ForumComment> comments = new ArrayList<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentForumBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() != null) {
            getActivity().setTitle("Forum");
        }

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        adapter = new CommentsAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(adapter);

        Bundle args = getArguments();
        if (args == null) {
            return;
        }

        forumId = args.getString(ARG_ID, null);
        String title = args.getString(ARG_TITLE, "");
        String createdByName = args.getString(ARG_CREATED_BY_NAME, "");
        String text = args.getString(ARG_TEXT, "");

        binding.textViewForumTitle.setText(title);
        binding.textViewForumCreatedBy.setText(createdByName.isEmpty() ? "Unknown" : createdByName);
        binding.textViewForumText.setText(text);
        updateCommentsCount();

        binding.buttonBack.setOnClickListener(v -> requireActivity()
                .getSupportFragmentManager()
                .popBackStack());

        loadCurrentUserName();
        binding.buttonSubmitComment.setOnClickListener(v -> createComment());
    }

    @Override
    public void onStart() {
        super.onStart();
        observeComments();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (commentsListener != null) {
            commentsListener.remove();
            commentsListener = null;
        }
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

    private void observeComments() {
        if (forumId == null || forumId.isEmpty()) {
            return;
        }

        commentsListener = db.collection(COLLECTION_FORUMS)
                .document(forumId)
                .collection(COLLECTION_COMMENTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        showToast(error.getMessage());
                        return;
                    }

                    comments.clear();
                    if (value != null) {
                        for (DocumentSnapshot document : value.getDocuments()) {
                            ForumComment comment = document.toObject(ForumComment.class);
                            if (comment != null) {
                                comment.setId(document.getId());
                                comments.add(comment);
                            }
                        }
                    }
                    adapter.notifyDataSetChanged();
                    updateCommentsCount();
                });
    }

    private void createComment() {
        if (forumId == null || forumId.isEmpty() || currentUser == null) {
            return;
        }

        String text = binding.editTextComment.getText().toString().trim();
        if (text.isEmpty()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Missing Field")
                    .setMessage("Comment is required.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        Map<String, Object> commentDoc = new HashMap<>();
        commentDoc.put("text", text);
        commentDoc.put("createdBy", currentUser.getUid());
        commentDoc.put("createdByName", currentUserName);
        commentDoc.put("createdAt", FieldValue.serverTimestamp());

        db.collection(COLLECTION_FORUMS)
                .document(forumId)
                .collection(COLLECTION_COMMENTS)
                .add(commentDoc)
                .addOnSuccessListener(unused -> binding.editTextComment.setText(""))
                .addOnFailureListener(e -> showToast(e.getMessage()));
    }

    private void deleteComment(ForumComment comment) {
        if (forumId == null || comment.getId() == null) {
            return;
        }

        db.collection(COLLECTION_FORUMS)
                .document(forumId)
                .collection(COLLECTION_COMMENTS)
                .document(comment.getId())
                .delete()
                .addOnFailureListener(e -> showToast(e.getMessage()));
    }

    private void updateCommentsCount() {
        int count = comments.size();
        binding.textViewCommentsCount.setText(count + (count == 1 ? " Comment" : " Comments"));
    }

    private String formatDate(Timestamp timestamp) {
        if (timestamp == null) {
            return "";
        }
        return new SimpleDateFormat("MM/dd/yyyy h:mma", Locale.US).format(new Date(timestamp.toDate().getTime()));
    }

    private void showToast(String message) {
        if (getContext() != null && message != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    private class CommentsAdapter extends RecyclerView.Adapter<CommentsAdapter.CommentViewHolder> {

        @NonNull
        @Override
        public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            CommentRowItemBinding rowBinding = CommentRowItemBinding.inflate(inflater, parent, false);
            return new CommentViewHolder(rowBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
            holder.bind(comments.get(position));
        }

        @Override
        public int getItemCount() {
            return comments.size();
        }

        class CommentViewHolder extends RecyclerView.ViewHolder {
            final CommentRowItemBinding rowBinding;

            CommentViewHolder(CommentRowItemBinding rowBinding) {
                super(rowBinding.getRoot());
                this.rowBinding = rowBinding;
            }

            void bind(ForumComment comment) {
                String name = comment.getCreatedByName();
                rowBinding.textViewCommentCreatedBy.setText(name == null || name.isEmpty() ? "Unknown" : name);
                rowBinding.textViewCommentText.setText(comment.getText() == null ? "" : comment.getText());
                rowBinding.textViewCommentCreatedAt.setText(formatDate(comment.getCreatedAt()));

                String uid = currentUser != null ? currentUser.getUid() : null;
                boolean isOwner = uid != null && uid.equals(comment.getCreatedBy());
                rowBinding.imageViewDelete.setVisibility(isOwner ? View.VISIBLE : View.GONE);
                rowBinding.imageViewDelete.setOnClickListener(v -> deleteComment(comment));
            }
        }
    }
}