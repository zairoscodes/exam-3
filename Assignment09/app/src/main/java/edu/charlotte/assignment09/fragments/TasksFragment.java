package edu.charlotte.assignment09.fragments;

import android.content.Context;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

import edu.charlotte.assignment09.databinding.FragmentTasksBinding;
import edu.charlotte.assignment09.databinding.TaskListItemBinding;
import edu.charlotte.assignment09.models.Task;


public class TasksFragment extends Fragment {
    public TasksFragment() {
        // Required empty public constructor
    }

    FragmentTasksBinding binding;
    TasksAdapter adapter;
    FirebaseAuth mAuth;
    FirebaseFirestore db;
    ListenerRegistration tasksListener;
    final List<Task> mTasks = new ArrayList<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTasksBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        adapter = new TasksAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerView.setAdapter(adapter);

        binding.buttonAddNew.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mListener.gotoAddTask();
            }
        });

        binding.buttonLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mAuth.signOut();
                mListener.logoutGotoLogin();
            }
        });

        loadTasks();
    }

    private void loadTasks() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            mListener.logoutGotoLogin();
            return;
        }

        tasksListener = db.collection("tasks")
                .whereEqualTo("userId", currentUser.getUid())
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Toast.makeText(getActivity(), error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }

                    mTasks.clear();
                    if (value != null) {
                        for (DocumentSnapshot document : value.getDocuments()) {
                            Task task = document.toObject(Task.class);
                            if (task != null) {
                                task.setId(document.getId());
                                mTasks.add(task);
                            }
                        }
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (tasksListener != null) {
            tasksListener.remove();
            tasksListener = null;
        }
    }

    class TasksAdapter extends RecyclerView.Adapter<TasksAdapter.TaskViewHolder>{
        @NonNull
        @Override
        public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TaskListItemBinding itemBinding = TaskListItemBinding.inflate(getLayoutInflater(), parent, false);
            return new TaskViewHolder(itemBinding);
        }

        @Override
        public int getItemCount() {
            return mTasks.size();
        }

        @Override
        public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
            holder.bind(mTasks.get(position));
        }

        class TaskViewHolder extends RecyclerView.ViewHolder{
            TaskListItemBinding itemBinding;
            public TaskViewHolder(TaskListItemBinding itemBinding) {
                super(itemBinding.getRoot());
                this.itemBinding = itemBinding;
            }

            public void bind(Task task){
                itemBinding.textViewName.setText(task.getName());
                itemBinding.textViewCategory.setText(task.getCategory());
                itemBinding.textViewPriority.setText(task.getPriorityName());

                itemBinding.imageView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (task.getId() == null) {
                            return;
                        }

                        db.collection("tasks")
                                .document(task.getId())
                                .delete()
                                .addOnFailureListener(e -> Toast.makeText(getActivity(), e.getMessage(), Toast.LENGTH_SHORT).show());
                    }
                });
            }
        }
    }


    TasksListener mListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof TasksListener) {
            mListener = (TasksListener) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement TasksListener");
        }
    }

    public interface TasksListener{
        void gotoAddTask();
        void logoutGotoLogin();
    }
}