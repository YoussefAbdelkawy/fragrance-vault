package com.joecode.fragrancevault;

import android.content.Intent;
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

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AddFragranceActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private List<Map<String, Object>> searchResults = new ArrayList<>();
    private Set<String> ownedFragrances = new HashSet<>();
    private SearchResultsAdapter adapter;
    // At the top of AddFragranceActivity, alongside barcodeLauncher:
    private final androidx.activity.result.ActivityResultLauncher<Intent> addLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            setResult(RESULT_OK); // bubble up to ShelfFragment
                            finish();
                        }
                    });

    private final androidx.activity.result.ActivityResultLauncher<ScanOptions> barcodeLauncher =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() != null) {
                    com.google.android.material.textfield.TextInputEditText etSearch = findViewById(R.id.etSearch);
                    etSearch.setText(result.getContents());
                    searchFragrances(result.getContents().toLowerCase());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_fragrance);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        RecyclerView recyclerView = findViewById(R.id.searchResultsRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SearchResultsAdapter(searchResults, ownedFragrances, this::addToCollection);
        recyclerView.setAdapter(adapter);

        // Load already owned fragrances to prevent duplicates
        loadOwnedFragrances();

        com.google.android.material.textfield.TextInputEditText etSearch = findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() >= 2) searchFragrances(s.toString().toLowerCase());
                else { searchResults.clear(); adapter.notifyDataSetChanged(); }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        ImageButton btnBarcode = findViewById(R.id.btnBarcode);
        btnBarcode.setOnClickListener(v -> {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                launchScanner();
            } else {
                androidx.core.app.ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.CAMERA}, 100);
            }
        });
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0 &&
                grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            launchScanner();
        } else {
            Toast.makeText(this, "Camera permission needed for barcode scanning", Toast.LENGTH_SHORT).show();
        }
    }

    private void launchScanner() {
        ScanOptions options = new ScanOptions();
        options.setPrompt("Scan fragrance barcode");
        options.setBeepEnabled(true);
        options.setOrientationLocked(true);
        barcodeLauncher.launch(options);
    }
    private void loadOwnedFragrances() {
        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();
        db.collection("users").document(uid).collection("collection")
                .get()
                .addOnSuccessListener(snapshots -> {
                    for (QueryDocumentSnapshot doc : snapshots) {
                        String name = doc.getString("name");
                        String brand = doc.getString("brand");
                        if (name != null && brand != null)
                            ownedFragrances.add((brand + "_" + name).toLowerCase());
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    private void searchFragrances(String query) {
        android.util.Log.d("SEARCH", "Searching for: " + query);
        db.collection("fragrances")
                .get()
                .addOnSuccessListener(snapshots -> {
                    android.util.Log.d("SEARCH", "Total docs: " + snapshots.size());
                    searchResults.clear();
                    View noResultsContainer = findViewById(R.id.noResultsContainer);

                    for (QueryDocumentSnapshot doc : snapshots) {
                        String name  = doc.getString("name");
                        String brand = doc.getString("brand");
                        String accords = "";
                        Object accordsObj = doc.get("mainAccords");
                        if (accordsObj instanceof List) {
                            accords = accordsObj.toString().toLowerCase();
                        }

                        boolean matches =
                                (name  != null && name.toLowerCase().contains(query)) ||
                                        (brand != null && brand.toLowerCase().contains(query)) ||
                                        accords.contains(query);

                        // Check notes
                        Object notesObj = doc.get("notes");
                        if (!matches && notesObj instanceof Map) {
                            matches = notesObj.toString().toLowerCase().contains(query);
                        }

                        if (matches) searchResults.add(doc.getData());
                    }

                    android.util.Log.d("SEARCH", "Matches found: " + searchResults.size());

                    boolean empty = searchResults.isEmpty();
                    noResultsContainer.setVisibility(empty ? View.VISIBLE : View.GONE);

                    if (empty) {
                        findViewById(R.id.btnAddManually).setOnClickListener(v -> {
                            Intent intent = new Intent(this, ManualAddActivity.class);
                            intent.putExtra("prefill_name", query);
                            addLauncher.launch(intent);
                        });
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        android.util.Log.e("SEARCH", "Failed: " + e.getMessage()));
    }

    private void addToCollection(Map<String, Object> fragrance) {


        if (auth.getCurrentUser() == null) {

            Toast.makeText(this, "Please sign in to add fragrances", Toast.LENGTH_SHORT).show();

            return;

        }


        String name = (String) fragrance.get("name");
        String brand = (String) fragrance.get("brand");
        String key = (brand + "_" + name).toLowerCase();

        if (ownedFragrances.contains(key)) {
            Toast.makeText(this, "Already in your collection!", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        Map<String, Object> entry = new HashMap<>(fragrance);
        entry.put("addedAt", System.currentTimeMillis());
        entry.put("type", "full_bottle");

        db.collection("users").document(uid).collection("collection")
                .add(entry)
                .addOnSuccessListener(ref -> {
                    ownedFragrances.add(key);
                    adapter.notifyDataSetChanged();
                    setResult(RESULT_OK);

                    View rootView = getWindow().getDecorView().getRootView();
                    com.google.android.material.snackbar.Snackbar snackbar =
                            com.google.android.material.snackbar.Snackbar.make(
                                    rootView, "✓  " + name + " added to your shelf", 1500);
                    snackbar.setBackgroundTint(0xFF1A1A1A);
                    snackbar.setTextColor(0xFFC9A96E);
                    snackbar.show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to add", Toast.LENGTH_SHORT).show());
    }

    static class SearchResultsAdapter extends RecyclerView.Adapter<SearchResultsAdapter.ViewHolder> {

        interface OnFragranceClick { void onClick(Map<String, Object> fragrance); }

        private final List<Map<String, Object>> items;
        private final Set<String> owned;
        private final OnFragranceClick listener;

        SearchResultsAdapter(List<Map<String, Object>> items, Set<String> owned, OnFragranceClick listener) {
            this.items = items;
            this.owned = owned;
            this.listener = listener;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_fragrance_search, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);
            String name = (String) item.get("name");
            String brand = (String) item.get("brand");
            String imageUrl = (String) item.get("imageUrl");

            holder.tvName.setText(name);
            holder.tvBrand.setText(brand);

            Object accords = item.get("mainAccords");
            if (accords instanceof List) {
                List<String> accordList = (List<String>) accords;
                holder.tvAccords.setText(String.join(" · ", accordList.subList(0, Math.min(3, accordList.size()))));
            }

            if (imageUrl != null && !imageUrl.isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(imageUrl)
                        .into(holder.ivBottle);
            }

            String key = (brand + "_" + name).toLowerCase();
            boolean isOwned = owned.contains(key);
            holder.tvAdded.setVisibility(isOwned ? View.VISIBLE : View.GONE);
            holder.itemView.setAlpha(isOwned ? 0.5f : 1f);
            holder.itemView.setOnClickListener(isOwned ? null : v -> listener.onClick(item));
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvBrand, tvAccords, tvAdded;
            ImageView ivBottle;
            ViewHolder(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvFragranceName);
                tvBrand = v.findViewById(R.id.tvFragranceBrand);
                tvAccords = v.findViewById(R.id.tvFragranceAccords);
                tvAdded = v.findViewById(R.id.tvAlreadyAdded);
                ivBottle = v.findViewById(R.id.ivBottle);
            }
        }
    }
}