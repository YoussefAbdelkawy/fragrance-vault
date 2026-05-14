package com.joecode.fragrancevault;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class AddToWishlistActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private List<Map<String, Object>> searchResults = new ArrayList<>();
    private RecyclerView.Adapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_to_wishlist);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(android.R.id.content), (v, insets) -> {
                    int top = insets.getInsets(
                            androidx.core.view.WindowInsetsCompat.Type.systemBars()).top;
                    v.setPadding(0, top, 0, 0);
                    return insets;
                });
        db   = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        RecyclerView rv = findViewById(R.id.searchResultsRecyclerView);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new WishlistSearchAdapter(searchResults, this::showTypeDialog);
        rv.setAdapter(adapter);

        com.google.android.material.textfield.TextInputEditText etSearch =
                findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() >= 2) searchFragrances(s.toString().toLowerCase());
                else { searchResults.clear(); adapter.notifyDataSetChanged(); }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    private void searchFragrances(String query) {
        db.collection("fragrances").get()
                .addOnSuccessListener(snapshots -> {
                    searchResults.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        String name  = doc.getString("name");
                        String brand = doc.getString("brand");
                        if ((name != null && name.toLowerCase().contains(query)) ||
                                (brand != null && brand.toLowerCase().contains(query))) {
                            searchResults.add(doc.getData());
                        }
                    }
                    adapter.notifyDataSetChanged();
                    TextView tvNoResults = findViewById(R.id.tvNoResults);
                    tvNoResults.setVisibility(
                            searchResults.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    private void showTypeDialog(Map<String, Object> fragrance) {
        String[] types = {"Full Bottle", "Sample", "Decant"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Adding as...")
                .setItems(types, (d, which) -> {
                    String type = which == 0 ? "full_bottle"
                            : which == 1 ? "sample" : "decant";
                    addToWishlist(fragrance, type);
                })
                .show();
    }

    private void addToWishlist(Map<String, Object> fragrance, String type) {
        String uid  = auth.getCurrentUser().getUid();
        String name = (String) fragrance.get("name");

        Map<String, Object> entry = new HashMap<>(fragrance);
        entry.put("addedAt",  System.currentTimeMillis());
        entry.put("type",     type);
        entry.put("priority", "medium");

        db.collection("users").document(uid).collection("wishlist")
                .add(entry)
                .addOnSuccessListener(ref -> {
                    Toast.makeText(this, "✓ " + name + " added to wishlist",
                            Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to add", Toast.LENGTH_SHORT).show());
    }

    // ── Search adapter ────────────────────────────────────────────

    static class WishlistSearchAdapter
            extends RecyclerView.Adapter<WishlistSearchAdapter.VH> {

        interface OnClick { void onClick(Map<String, Object> item); }
        private final List<Map<String, Object>> items;
        private final OnClick listener;

        WishlistSearchAdapter(List<Map<String, Object>> items, OnClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_fragrance_search, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH holder, int position) {
            Map<String, Object> item = items.get(position);
            holder.tvName.setText((String) item.get("name"));
            holder.tvBrand.setText((String) item.get("brand"));
            Object accords = item.get("mainAccords");
            if (accords instanceof List) {
                List<String> list = (List<String>) accords;
                holder.tvAccords.setText(
                        String.join(" · ", list.subList(0, Math.min(3, list.size()))));
            }
            String imageUrl = (String) item.get("imageUrl");
            if (imageUrl != null && !imageUrl.isEmpty()) {
                Glide.with(holder.itemView.getContext()).load(imageUrl).into(holder.ivBottle);
            }
            holder.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvBrand, tvAccords;
            ImageView ivBottle;
            VH(View v) {
                super(v);
                tvName   = v.findViewById(R.id.tvFragranceName);
                tvBrand  = v.findViewById(R.id.tvFragranceBrand);
                tvAccords = v.findViewById(R.id.tvFragranceAccords);
                ivBottle = v.findViewById(R.id.ivBottle);
            }
        }
    }
}