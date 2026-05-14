package com.joecode.fragrancevault;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class WishlistFragment extends Fragment {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private List<Map<String, Object>> wishlistItems = new ArrayList<>();
    private List<Map<String, Object>> collectionAccords = new ArrayList<>();
    private WishlistAdapter adapter;
    private String currentFilter = "all";

    private RecyclerView recyclerView;
    private LinearLayout emptyState;
    private TextView tvTotalCost;
    private TextView chipAll, chipFullBottle, chipSample;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_wishlist, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db   = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        recyclerView   = view.findViewById(R.id.rvWishlist);
        emptyState     = view.findViewById(R.id.emptyState);
        tvTotalCost    = view.findViewById(R.id.tvTotalCost);
        chipAll        = view.findViewById(R.id.chipAll);
        chipFullBottle = view.findViewById(R.id.chipFullBottle);
        chipSample     = view.findViewById(R.id.chipSample);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new WishlistAdapter(wishlistItems, this::moveToShelf);
        recyclerView.setAdapter(adapter);

        chipAll.setOnClickListener(v -> {
            currentFilter = "all";
            setChipSelected(chipAll, chipFullBottle, chipSample);
            filterAndShow();
        });
        chipFullBottle.setOnClickListener(v -> {
            currentFilter = "full_bottle";
            setChipSelected(chipFullBottle, chipAll, chipSample);
            filterAndShow();
        });
        chipSample.setOnClickListener(v -> {
            currentFilter = "sample";
            setChipSelected(chipSample, chipAll, chipFullBottle);
            filterAndShow();
        });

        view.findViewById(R.id.btnAddToWishlist).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), AddToWishlistActivity.class)));

        view.findViewById(R.id.fabAddWishlist).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), AddToWishlistActivity.class)));

        loadCollectionAccords();
        loadWishlist();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadWishlist();
    }

    private void loadCollectionAccords() {
        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();
        db.collection("users").document(uid).collection("collection")
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (!isAdded()) return;
                    collectionAccords.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Map<String, Object> item = doc.getData();
                        Object accords = item.get("mainAccords");
                        if (accords instanceof List) {
                            Map<String, Object> entry = new HashMap<>();
                            entry.put("name", item.get("name"));
                            entry.put("accords", accords);
                            collectionAccords.add(entry);
                        }
                    }
                    adapter.setCollectionAccords(collectionAccords);
                    adapter.notifyDataSetChanged();
                });
    }

    private void loadWishlist() {
        if (auth.getCurrentUser() == null) {
            emptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        db.collection("users").document(uid).collection("wishlist")
                .orderBy("addedAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (!isAdded()) return;
                    wishlistItems.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Map<String, Object> data = sanitizeForIntent(doc.getData());
                        data.put("docId", doc.getId());
                        wishlistItems.add(data);
                    }
                    filterAndShow();
                    updateTotalCost();
                });
    }

    static HashMap<String, Object> sanitizeForIntent(Map<String, Object> raw) {
        HashMap<String, Object> clean = new HashMap<>();
        for (Map.Entry<String, Object> e : raw.entrySet()) {
            Object v = e.getValue();
            if (v == null || v instanceof String || v instanceof Boolean || v instanceof Number) {
                clean.put(e.getKey(), v);
            } else if (v instanceof Timestamp) {
                clean.put(e.getKey(), ((Timestamp) v).toDate().getTime());
            } else if (v instanceof List) {
                clean.put(e.getKey(), v);
            } else if (v instanceof Map) {
                clean.put(e.getKey(), v);
            }
            // DocumentReference, GeoPoint, Blob — drop silently
        }
        return clean;
    }

    private void filterAndShow() {
        List<Map<String, Object>> filtered = new ArrayList<>();
        for (Map<String, Object> item : wishlistItems) {
            String type = (String) item.get("type");
            if (currentFilter.equals("all") ||
                    (currentFilter.equals("full_bottle") && "full_bottle".equals(type)) ||
                    (currentFilter.equals("sample") && ("sample".equals(type) || "decant".equals(type)))) {
                filtered.add(item);
            }
        }
        adapter.setItems(filtered);
        adapter.notifyDataSetChanged();
        boolean isEmpty = filtered.isEmpty();
        emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private void updateTotalCost() {
        double total = 0;
        for (Map<String, Object> item : wishlistItems) {
            Object price = item.get("price");
            if (price instanceof Number) {
                total += ((Number) price).doubleValue();
            }
        }
        tvTotalCost.setText(String.format(Locale.getDefault(),
                "Total wishlist value: $%.0f", total));
        tvTotalCost.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
    }

    private void moveToShelf(Map<String, Object> item) {
        if (auth.getCurrentUser() == null) return;
        String uid   = auth.getCurrentUser().getUid();
        String docId = (String) item.get("docId");
        String name  = (String) item.get("name");

        Map<String, Object> shelfEntry = new HashMap<>(item);
        shelfEntry.remove("docId");
        shelfEntry.put("addedAt", System.currentTimeMillis());
        shelfEntry.put("type",    "full_bottle");
        shelfEntry.put("status",  "owned");

        db.collection("users").document(uid).collection("collection")
                .add(shelfEntry)
                .addOnSuccessListener(ref ->
                        db.collection("users").document(uid)
                                .collection("wishlist").document(docId)
                                .delete()
                                .addOnSuccessListener(unused -> {
                                    wishlistItems.removeIf(i ->
                                            docId.equals(i.get("docId")));
                                    filterAndShow();
                                    updateTotalCost();
                                    showConfetti();
                                    Toast.makeText(getContext(),
                                            "🎉 " + name + " moved to your shelf!",
                                            Toast.LENGTH_LONG).show();
                                }));
    }

    private void showConfetti() {
        if (getView() == null) return;
        ConfettiView confetti = new ConfettiView(getContext());
        ViewGroup root = (ViewGroup) getView();
        root.addView(confetti);
        confetti.start(() -> root.removeView(confetti));
    }

    private void setChipSelected(TextView selected, TextView... others) {
        selected.setBackgroundResource(R.drawable.chip_selected);
        selected.setTextColor(0xFF111111);
        for (TextView other : others) {
            other.setBackgroundResource(R.drawable.chip_unselected);
            other.setTextColor(0xFFC9A96E);
        }
    }

    // ── Adapter ───────────────────────────────────────────────────

    static class WishlistAdapter extends RecyclerView.Adapter<WishlistAdapter.VH> {

        interface OnMove { void onMove(Map<String, Object> item); }

        private List<Map<String, Object>> items = new ArrayList<>();
        private List<Map<String, Object>> collectionAccords = new ArrayList<>();
        private final OnMove moveListener;

        WishlistAdapter(List<Map<String, Object>> items, OnMove moveListener) {
            this.items = items;
            this.moveListener = moveListener;
        }

        void setItems(List<Map<String, Object>> items) { this.items = items; }
        void setCollectionAccords(List<Map<String, Object>> accords) {
            this.collectionAccords = accords;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_wishlist, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Map<String, Object> item = items.get(position);

            holder.tvName.setText((String) item.get("name"));
            holder.tvBrand.setText((String) item.get("brand"));

            // Type badge
            String type = (String) item.get("type");
            if ("sample".equals(type) || "decant".equals(type)) {
                holder.tvTypeBadge.setText("Sample/Decant");
                holder.tvTypeBadge.setVisibility(View.VISIBLE);
            } else {
                holder.tvTypeBadge.setVisibility(View.GONE);
            }

            // Price
            Object price = item.get("price");
            if (price instanceof Number) {
                holder.tvPrice.setText(String.format(Locale.getDefault(),
                        "$%.0f", ((Number) price).doubleValue()));
                holder.tvPrice.setVisibility(View.VISIBLE);
            } else {
                holder.tvPrice.setVisibility(View.GONE);
            }

            // Blind buy score
            Object score = item.get("blindBuyScore");
            if (score instanceof Number) {
                double s = ((Number) score).doubleValue();
                holder.tvBlindBuy.setVisibility(View.VISIBLE);
                holder.tvBlindBuy.setText(String.format(Locale.getDefault(),
                        "Blind Buy: %.0f/10", s));
                if (s >= 7) holder.tvBlindBuy.setTextColor(0xFF4CAF50);
                else if (s >= 4) holder.tvBlindBuy.setTextColor(0xFFFFC107);
                else holder.tvBlindBuy.setTextColor(0xFFE53935);
            } else {
                holder.tvBlindBuy.setVisibility(View.GONE);
            }

            // Similar to owned
            String similarTo = findSimilarOwned(item);
            if (similarTo != null) {
                holder.tvSimilarBadge.setVisibility(View.VISIBLE);
                holder.tvSimilarBadge.setText("≈ Similar to " + similarTo + " you own");
            } else {
                holder.tvSimilarBadge.setVisibility(View.GONE);
            }

            // Priority bar
            String priority = (String) item.get("priority");
            if ("high".equals(priority)) {
                holder.viewPriority.setBackgroundColor(0xFFE53935);
            } else if ("medium".equals(priority)) {
                holder.viewPriority.setBackgroundColor(0xFFFFC107);
            } else {
                holder.viewPriority.setBackgroundColor(0xFF444444);
            }

            // Note
            String note = (String) item.get("notes");
            if (note != null && !note.isEmpty()) {
                holder.tvNote.setVisibility(View.VISIBLE);
                holder.tvNote.setText("\" " + note + " \"");
            } else {
                holder.tvNote.setVisibility(View.GONE);
            }

            holder.btnMoveToShelf.setOnClickListener(v -> moveListener.onMove(item));

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(holder.itemView.getContext(),
                        FragranceDetailActivity.class);
                intent.putExtra("fragrance", new HashMap<>(item));
                holder.itemView.getContext().startActivity(intent);
            });
        }

        private String findSimilarOwned(Map<String, Object> wishItem) {
            Object wishAccordsObj = wishItem.get("mainAccords");
            if (!(wishAccordsObj instanceof List)) return null;
            List<String> wishAccords = (List<String>) wishAccordsObj;
            for (Map<String, Object> owned : collectionAccords) {
                Object ownedAccordsObj = owned.get("accords");
                if (!(ownedAccordsObj instanceof List)) continue;
                List<String> ownedAccords = (List<String>) ownedAccordsObj;
                int matches = 0;
                for (String wa : wishAccords)
                    for (String oa : ownedAccords)
                        if (wa.equalsIgnoreCase(oa)) matches++;
                if (matches >= 2) return (String) owned.get("name");
            }
            return null;
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvBrand, tvPrice, tvBlindBuy,
                    tvSimilarBadge, tvTypeBadge, tvNote;
            View viewPriority;
            MaterialButton btnMoveToShelf;

            VH(View v) {
                super(v);
                tvName         = v.findViewById(R.id.tvName);
                tvBrand        = v.findViewById(R.id.tvBrand);
                tvPrice        = v.findViewById(R.id.tvPrice);
                tvBlindBuy     = v.findViewById(R.id.tvBlindBuy);
                tvSimilarBadge = v.findViewById(R.id.tvSimilarBadge);
                tvTypeBadge    = v.findViewById(R.id.tvTypeBadge);
                tvNote         = v.findViewById(R.id.tvNote);
                viewPriority   = v.findViewById(R.id.viewPriority);
                btnMoveToShelf = v.findViewById(R.id.btnMoveToShelf);
            }
        }
    }
}