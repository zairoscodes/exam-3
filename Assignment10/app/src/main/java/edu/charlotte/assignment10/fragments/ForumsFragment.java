package edu.charlotte.assignment10.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import edu.charlotte.assignment10.Forum;
import edu.charlotte.assignment10.databinding.ForumRowItemBinding;
import edu.charlotte.assignment10.databinding.FragmentForumsBinding;

public class ForumsFragment extends Fragment {
    private static final String COLLECTION_FORUMS = "forums";
    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_COMMENTS = "comments";

    public ForumsFragment() {
        // Required empty public constructor
    }

    FragmentForumsBinding binding;
    ForumsAdapter adapter;
    FirebaseFirestore db;
    FirebaseAuth mAuth;
    FirebaseUser currentUser;
    ListenerRegistration forumsListener;
    ListenerRegistration usersListener;

    final List<Forum> forums = new ArrayList<>();
    final Map<String, String> userNames = new HashMap<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentForumsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() != null) {
            getActivity().setTitle("Forums");
        }

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        adapter = new ForumsAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(adapter);

        binding.buttonLogout.setOnClickListener(v -> {
            mAuth.signOut();
            mListener.logout();
        });

        binding.buttonCreateForum.setOnClickListener(v -> mListener.createNewForum());
    }

    @Override
    public void onStart() {
        super.onStart();
        observeUsers();
        observeForums();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (forumsListener != null) {
            forumsListener.remove();
            forumsListener = null;
        }
        if (usersListener != null) {
            usersListener.remove();
            usersListener = null;
        }
    }

    private void observeUsers() {
        usersListener = db.collection(COLLECTION_USERS)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        showToast(error.getMessage());
                        return;
                    }

                    userNames.clear();
                    if (value != null) {
                        for (DocumentSnapshot document : value.getDocuments()) {
                            String name = document.getString("name");
                            if (name != null && !name.isEmpty()) {
                                userNames.put(document.getId(), name);
                            }
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void observeForums() {
        forumsListener = db.collection(COLLECTION_FORUMS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        showToast(error.getMessage());
                        return;
                    }

                    forums.clear();
                    if (value != null) {
                        for (DocumentSnapshot document : value.getDocuments()) {
                            Forum forum = document.toObject(Forum.class);
                            if (forum != null) {
                                forum.setId(document.getId());
                                forums.add(forum);
                            }
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void toggleLike(Forum forum) {
        if (currentUser == null || forum.getId() == null) {
            return;
        }

        String uid = currentUser.getUid();
        boolean liked = forum.getLikedBy().containsKey(uid) && Boolean.TRUE.equals(forum.getLikedBy().get(uid));
        Map<String, Object> updates = new HashMap<>();
        if (liked) {
            updates.put("likedBy." + uid, com.google.firebase.firestore.FieldValue.delete());
        } else {
            updates.put("likedBy." + uid, true);
        }

        db.collection(COLLECTION_FORUMS)
                .document(forum.getId())
                .set(updates, SetOptions.merge())
                .addOnFailureListener(e -> showToast(e.getMessage()));
    }

    private void deleteForum(Forum forum) {
        if (forum.getId() == null) {
            return;
        }
        CollectionReference commentsRef = db.collection(COLLECTION_FORUMS)
                .document(forum.getId())
                .collection(COLLECTION_COMMENTS);
        deleteCommentsInBatches(commentsRef, forum.getId());
    }

    private void deleteCommentsInBatches(CollectionReference commentsRef, String forumId) {
        commentsRef.limit(400).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        deleteForumDocument(forumId);
                        return;
                    }

                    WriteBatch batch = db.batch();
                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        batch.delete(document.getReference());
                    }

                    batch.commit()
                            .addOnSuccessListener(v -> deleteCommentsInBatches(commentsRef, forumId))
                            .addOnFailureListener(e -> showToast(e.getMessage()));
                })
                .addOnFailureListener(e -> showToast(e.getMessage()));
    }

    private void deleteForumDocument(String forumId) {
        db.collection(COLLECTION_FORUMS)
                .document(forumId)
                .delete()
                .addOnFailureListener(e -> showToast(e.getMessage()));
    }

    private void showToast(String message) {
        if (getContext() != null && message != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    private String resolveCreatorName(Forum forum) {
        String byName = forum.getCreatedByName();
        if (byName != null && !byName.isEmpty()) {
            return byName;
        }

        String uid = forum.getCreatedBy();
        if (uid != null && userNames.containsKey(uid)) {
            return userNames.get(uid);
        }

        return "Unknown";
    }

    private String formatLikesDate(Forum forum) {
        int likes = forum.getLikedBy().size();
        Timestamp timestamp = forum.getCreatedAt();
        if (timestamp == null) {
            return likes + " Likes";
        }

        Date createdDate = timestamp.toDate();
        String dateText = new SimpleDateFormat("MM/dd/yyyy h:mma", Locale.US).format(createdDate);
        return likes + " Likes | " + dateText;
    }

    private class ForumsAdapter extends RecyclerView.Adapter<ForumsAdapter.ForumViewHolder> {

        @NonNull
        @Override
        public ForumViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(parent.getContext());
            ForumRowItemBinding rowBinding = ForumRowItemBinding.inflate(inflater, parent, false);
            return new ForumViewHolder(rowBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ForumViewHolder holder, int position) {
            Forum forum = forums.get(position);
            holder.bind(forum);
        }

        @Override
        public int getItemCount() {
            return forums.size();
        }

        class ForumViewHolder extends RecyclerView.ViewHolder {
            final ForumRowItemBinding rowBinding;

            ForumViewHolder(ForumRowItemBinding rowBinding) {
                super(rowBinding.getRoot());
                this.rowBinding = rowBinding;
            }

            void bind(Forum forum) {
                rowBinding.textViewForumTitle.setText(forum.getTitle());
                rowBinding.textViewForumCreatedBy.setText(resolveCreatorName(forum));
                rowBinding.textViewForumText.setText(forum.getText());
                rowBinding.textViewForumLikesDate.setText(formatLikesDate(forum));

                String uid = currentUser != null ? currentUser.getUid() : null;
                boolean userOwnsForum = uid != null && uid.equals(forum.getCreatedBy());
                rowBinding.imageViewDelete.setVisibility(userOwnsForum ? View.VISIBLE : View.GONE);

                boolean userLiked = uid != null
                        && forum.getLikedBy().containsKey(uid)
                        && Boolean.TRUE.equals(forum.getLikedBy().get(uid));
                rowBinding.imageViewLike.setImageResource(userLiked
                        ? edu.charlotte.assignment10.R.drawable.like_favorite
                        : edu.charlotte.assignment10.R.drawable.like_not_favorite);

                rowBinding.imageViewDelete.setOnClickListener(v -> deleteForum(forum));
                rowBinding.imageViewLike.setOnClickListener(v -> toggleLike(forum));
                rowBinding.getRoot().setOnClickListener(v -> {
                    forum.setCreatedByName(resolveCreatorName(forum));
                    mListener.openForum(forum);
                });
            }
        }
    }

    ForumsListener mListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        mListener = (ForumsListener) context;
    }

    public interface ForumsListener {
        void logout();
        void createNewForum();
        void openForum(Forum forum);
    }
}