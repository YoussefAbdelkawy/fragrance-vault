package com.joecode.fragrancevault;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        MaterialButton btnAdminPanel = view.findViewById(R.id.btnAdminPanel);
        btnAdminPanel.setVisibility(View.GONE); // hidden by default
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            btnAdminPanel.setVisibility(View.GONE);

            return;

        }
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        FirebaseFirestore.getInstance()
                .collection("admins").document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        btnAdminPanel.setVisibility(View.VISIBLE);
                        btnAdminPanel.setOnClickListener(v ->
                                startActivity(new Intent(getActivity(), AdminActivity.class)));
                    }
                });
        // Temporary sign out button for testing
        view.findViewById(R.id.btnSignOut).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(getActivity(), LoginActivity.class));
            getActivity().finishAffinity();
        });
    }
}