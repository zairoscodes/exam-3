package edu.charlotte.assignment09.fragments;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import edu.charlotte.assignment09.databinding.FragmentAddTaskBinding;
import edu.charlotte.assignment09.models.Priority;
import edu.charlotte.assignment09.models.Task;

public class AddTaskFragment extends Fragment {
    private Priority selectedPriority;
    private String selectedCategory;

    public void setSelectedPriority(Priority selectedPriority) {
        this.selectedPriority = selectedPriority;
        if (binding != null && selectedPriority != null) {
            binding.textViewPriority.setText(selectedPriority.getName());
        }
    }

    public void setSelectedCategory(String selectedCategory) {
        this.selectedCategory = selectedCategory;
        if (binding != null && selectedCategory != null) {
            binding.textViewCategory.setText(selectedCategory);
        }
    }

    public AddTaskFragment() {
        // Required empty public constructor
    }

    FragmentAddTaskBinding binding;
    FirebaseFirestore db;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentAddTaskBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();

        binding.buttonSelectCategory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mListener.gotoSelectCategory();
            }
        });

        binding.buttonSelectPriority.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mListener.gotoSelectPriority();
            }
        });

        binding.buttonSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                if (currentUser == null) {
                    Toast.makeText(getActivity(), "Please login first.", Toast.LENGTH_SHORT).show();
                    return;
                }

                String name = binding.editTextName.getText().toString().trim();
                if (TextUtils.isEmpty(name)) {
                    Toast.makeText(getActivity(), "Name is required.", Toast.LENGTH_SHORT).show();
                } else if (selectedCategory == null) {
                    Toast.makeText(getActivity(), "Category is required.", Toast.LENGTH_SHORT).show();
                } else if (selectedPriority == null) {
                    Toast.makeText(getActivity(), "Priority is required.", Toast.LENGTH_SHORT).show();
                } else {
                    Task task = new Task(
                            name,
                            selectedCategory,
                            selectedPriority.getName(),
                            selectedPriority.getLevel(),
                            currentUser.getUid()
                    );

                    db.collection("tasks")
                            .add(task)
                            .addOnSuccessListener(documentReference -> {
                                task.setId(documentReference.getId());
                                mListener.onTaskAdded(task);
                            })
                            .addOnFailureListener(e -> Toast.makeText(getActivity(), e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            }
        });

        if(selectedCategory != null) {
            binding.textViewCategory.setText(selectedCategory);
        } else {
            binding.textViewCategory.setText("N/A");
        }

        if(selectedPriority != null) {
            binding.textViewPriority.setText(selectedPriority.getName());
        } else {
            binding.textViewPriority.setText("N/A");
        }
    }

    AddTaskListener mListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof AddTaskListener) {
            mListener = (AddTaskListener) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement AddTaskListener");
        }
    }

    public interface AddTaskListener {
        void gotoSelectPriority();
        void gotoSelectCategory();
        void onTaskAdded(Task task);
        void onCancelSelection();
    }
}