package edu.charlotte.assignment10.fragments;

import android.content.Context;
import android.os.Bundle;
import androidx.appcompat.app.AlertDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import java.util.HashMap;
import java.util.Map;

import edu.charlotte.assignment10.databinding.FragmentSignUpBinding;


public class SignUpFragment extends Fragment {
    public SignUpFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    FragmentSignUpBinding binding;
    FirebaseAuth mAuth;
    FirebaseFirestore db;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSignUpBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getActivity() != null) {
            getActivity().setTitle("Create New Account");
        }

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        binding.buttonCancel.setOnClickListener(v -> mListener.cancelCreateAccount());

        binding.buttonSignup.setOnClickListener(v -> {
            String name = binding.editTextName.getText().toString().trim();
            String email = binding.editTextEmail.getText().toString().trim();
            String password = binding.editTextPassword.getText().toString().trim();

            if (name.isEmpty()) {
                showErrorDialog("Missing Field", "Name is required.");
                return;
            }

            if (email.isEmpty()) {
                showErrorDialog("Missing Field", "Email is required.");
                return;
            }

            if (password.isEmpty()) {
                showErrorDialog("Missing Field", "Password is required.");
                return;
            }

            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(requireActivity(), task -> {
                        if (task.isSuccessful()) {
                            String uid = mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : null;
                            if (uid == null) {
                                showErrorDialog("Registration Failed", "Could not load the signed in user.");
                                return;
                            }

                            Map<String, Object> userDoc = new HashMap<>();
                            userDoc.put("name", name);
                            userDoc.put("email", email);

                            db.collection("users")
                                    .document(uid)
                                    .set(userDoc)
                                    .addOnSuccessListener(unused -> mListener.loginSuccess())
                                    .addOnFailureListener(e -> showErrorDialog("Registration Failed", e.getMessage()));
                        } else {
                            String message = task.getException() != null
                                    ? task.getException().getMessage()
                                    : "Registration failed. Please try again.";
                            showErrorDialog("Registration Failed", message);
                        }
                    });
        });

    }

    private void showErrorDialog(String title, String message) {
        new AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    SignUpListener mListener;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            mListener = (SignUpListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString()
                    + " must implement SignUpListener");
        }
    }

    public interface SignUpListener {
        void loginSuccess();
        void cancelCreateAccount();
    }
}