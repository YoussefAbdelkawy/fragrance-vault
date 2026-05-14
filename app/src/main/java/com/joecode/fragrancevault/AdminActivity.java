package com.joecode.fragrancevault;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class AdminActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private List<Map<String, Object>> pendingList = new ArrayList<>();
    private PendingAdapter adapter;
    private boolean isSuperAdmin = false;

    private RecyclerView rvPending;
    private LinearLayout layoutManageAdmins;
    private RecyclerView rvAdmins;
    private TextInputEditText etSearchUser;
    private TextView tvPendingCount;
    private AdminListAdapter adminAdapter;
    private List<Map<String, Object>> adminList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        db   = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        tvPendingCount     = findViewById(R.id.tvPendingCount);
        rvPending          = findViewById(R.id.rvPending);
        layoutManageAdmins = findViewById(R.id.layoutManageAdmins);
        rvAdmins           = findViewById(R.id.rvAdmins);
        etSearchUser       = findViewById(R.id.etSearchUser);

        rvPending.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PendingAdapter(pendingList, item -> {
            Intent intent = new Intent(this, PendingDetailActivity.class);
            intent.putExtra("fragrance", new HashMap<>(item));
            startActivity(intent);
        });
        rvPending.setAdapter(adapter);

        rvAdmins.setLayoutManager(new LinearLayoutManager(this));
        adminAdapter = new AdminListAdapter(adminList, this::revokeAdmin);
        rvAdmins.setAdapter(adminAdapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Tabs
        TextView chipPending = findViewById(R.id.chipPending);
        TextView chipAdmins  = findViewById(R.id.chipAdmins);

        chipPending.setOnClickListener(v -> {
            rvPending.setVisibility(View.VISIBLE);
            layoutManageAdmins.setVisibility(View.GONE);
            setChipSelected(chipPending, chipAdmins);
        });

        chipAdmins.setOnClickListener(v -> {
            rvPending.setVisibility(View.GONE);
            layoutManageAdmins.setVisibility(View.VISIBLE);
            setChipSelected(chipAdmins, chipPending);
            loadAdmins();
        });

        MaterialButton btnGrantAdmin = findViewById(R.id.btnGrantAdmin);
        btnGrantAdmin.setOnClickListener(v -> {
            String email = etSearchUser.getText().toString().trim();
            if (!email.isEmpty()) grantAdminByEmail(email);
        });

        checkSuperAdmin();
        loadPending();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPending();
    }

    private void setChipSelected(TextView selected, TextView unselected) {
        selected.setBackgroundResource(R.drawable.chip_selected);
        selected.setTextColor(0xFF111111);
        unselected.setBackgroundResource(R.drawable.chip_unselected);
        unselected.setTextColor(0xFFC9A96E);
    }

    // ── Data ──────────────────────────────────────────────────────

    private void loadPending() {
        db.collection("fragrances_pending")
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(snapshots -> {
                    pendingList.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Map<String, Object> data = new HashMap<>(doc.getData());
                        data.put("docId", doc.getId());
                        pendingList.add(data);
                    }
                    adapter.notifyDataSetChanged();
                    tvPendingCount.setText(pendingList.size() + " pending");
                });
    }

    private void loadAdmins() {
        db.collection("admins")
                .get()
                .addOnSuccessListener(snapshots -> {
                    adminList.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Map<String, Object> data = new HashMap<>(doc.getData());
                        data.put("uid", doc.getId());
                        adminList.add(data);
                    }
                    adminAdapter.notifyDataSetChanged();
                });
    }

    private void checkSuperAdmin() {
        String uid = auth.getCurrentUser().getUid();
        db.collection("admins").document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Boolean superAdmin = doc.getBoolean("superAdmin");
                        isSuperAdmin = superAdmin != null && superAdmin;
                        TextView chipAdmins = findViewById(R.id.chipAdmins);
                        chipAdmins.setVisibility(isSuperAdmin ? View.VISIBLE : View.GONE);
                    }
                });
    }

    // ── Admin management ──────────────────────────────────────────

    private void grantAdminByEmail(String email) {
        db.collection("users")
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (snapshots.isEmpty()) {
                        Toast.makeText(this, "No user found with that email", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    DocumentSnapshot userDoc = snapshots.getDocuments().get(0);
                    String targetUid   = userDoc.getId();
                    String targetEmail = userDoc.getString("email");

                    Map<String, Object> adminEntry = new HashMap<>();
                    adminEntry.put("email",      targetEmail);
                    adminEntry.put("grantedBy",  auth.getCurrentUser().getUid());
                    adminEntry.put("grantedAt",  System.currentTimeMillis());
                    adminEntry.put("superAdmin", false);

                    db.collection("admins").document(targetUid)
                            .set(adminEntry)
                            .addOnSuccessListener(unused -> {
                                etSearchUser.setText("");
                                Toast.makeText(this, "✓ Admin granted to " + targetEmail,
                                        Toast.LENGTH_SHORT).show();
                                loadAdmins();
                            });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error finding user", Toast.LENGTH_SHORT).show());
    }

    private void revokeAdmin(Map<String, Object> admin) {
        Boolean isSuper = (Boolean) admin.get("superAdmin");
        if (isSuper != null && isSuper) {
            Toast.makeText(this, "Cannot revoke a super admin", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid   = (String) admin.get("uid");
        String email = (String) admin.get("email");

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Revoke Admin")
                .setMessage("Remove admin access for " + email + "?")
                .setPositiveButton("Revoke", (d, w) ->
                        db.collection("admins").document(uid)
                                .delete()
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Admin revoked", Toast.LENGTH_SHORT).show();
                                    loadAdmins();
                                }))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ── Pending adapter ───────────────────────────────────────────

    static class PendingAdapter extends RecyclerView.Adapter<PendingAdapter.VH> {
        interface OnClick { void onClick(Map<String, Object> item); }
        private final List<Map<String, Object>> items;
        private final OnClick listener;

        PendingAdapter(List<Map<String, Object>> items, OnClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_pending_fragrance, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Map<String, Object> item = items.get(position);
            holder.tvName.setText((String) item.get("name"));
            holder.tvBrand.setText((String) item.get("brand"));
            Object ts = item.get("submittedAt");
            if (ts instanceof Long) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat(
                        "MMM dd, yyyy", java.util.Locale.getDefault());
                holder.tvDate.setText("Submitted " + sdf.format(new Date((Long) ts)));
            }
            holder.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvBrand, tvDate;
            VH(View v) {
                super(v);
                tvName  = v.findViewById(R.id.tvName);
                tvBrand = v.findViewById(R.id.tvBrand);
                tvDate  = v.findViewById(R.id.tvDate);
            }
        }
    }

    // ── Admin list adapter ────────────────────────────────────────

    static class AdminListAdapter extends RecyclerView.Adapter<AdminListAdapter.VH> {
        interface OnRevoke { void onRevoke(Map<String, Object> admin); }
        private final List<Map<String, Object>> items;
        private final OnRevoke listener;

        AdminListAdapter(List<Map<String, Object>> items, OnRevoke listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_admin, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Map<String, Object> item = items.get(position);
            holder.tvEmail.setText((String) item.get("email"));
            Boolean superAdmin = (Boolean) item.get("superAdmin");
            if (superAdmin != null && superAdmin) {
                holder.tvRole.setText("Super Admin");
                holder.tvRole.setTextColor(0xFFC9A96E);
                holder.btnRevoke.setVisibility(View.GONE);
            } else {
                holder.tvRole.setText("Admin");
                holder.tvRole.setTextColor(0xFF888888);
                holder.btnRevoke.setVisibility(View.VISIBLE);
                holder.btnRevoke.setOnClickListener(v -> listener.onRevoke(item));
            }
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvEmail, tvRole;
            MaterialButton btnRevoke;
            VH(View v) {
                super(v);
                tvEmail   = v.findViewById(R.id.tvEmail);
                tvRole    = v.findViewById(R.id.tvRole);
                btnRevoke = v.findViewById(R.id.btnRevoke);
            }
        }
    }
}