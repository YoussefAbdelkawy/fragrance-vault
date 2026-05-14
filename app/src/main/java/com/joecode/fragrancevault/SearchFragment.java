package com.joecode.fragrancevault;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class SearchFragment extends Fragment {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private List<Map<String, Object>> allFragrances   = new ArrayList<>();
    private List<Map<String, Object>> displayList     = new ArrayList<>();
    private List<Map<String, Object>> compareList     = new ArrayList<>();
    private List<Map<String, Object>> collectionItems = new ArrayList<>();
    private SearchAdapter adapter;

    // Filters
    private String selectedGender    = null;
    private String selectedSeason    = null;
    private String selectedLongevity = null;
    private String selectedSillage   = null;
    private String currentQuery      = "";

    // Views
    private TextInputEditText etSearch;
    private RecyclerView rvResults;
    private LinearLayout emptyState;
    private LinearLayout fabCompare;
    private TextView tvCompareCount;
    private TextView chipGenderAll, chipMale, chipFemale, chipUnisex;
    private TextView chipSeasonAll, chipSpring, chipSummer, chipFall, chipWinter;
    private TextView chipLongevityAll, chipLongevityModerate,
            chipLongevityLong, chipLongevityVeryLong;
    private TextView chipSillageAll, chipSillageSoft,
            chipSillageModerate, chipSillageStrong;
    private TextView tvResultCount;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db   = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        etSearch      = view.findViewById(R.id.etSearch);
        rvResults     = view.findViewById(R.id.rvResults);
        emptyState    = view.findViewById(R.id.emptyState);
        fabCompare    = view.findViewById(R.id.fabCompare);
        tvCompareCount = view.findViewById(R.id.tvCompareCount);
        tvResultCount  = view.findViewById(R.id.tvResultCount);

        // Gender chips
        chipGenderAll = view.findViewById(R.id.chipGenderAll);
        chipMale      = view.findViewById(R.id.chipMale);
        chipFemale    = view.findViewById(R.id.chipFemale);
        chipUnisex    = view.findViewById(R.id.chipUnisex);

        // Season chips
        chipSeasonAll = view.findViewById(R.id.chipSeasonAll);
        chipSpring    = view.findViewById(R.id.chipSpring);
        chipSummer    = view.findViewById(R.id.chipSummer);
        chipFall      = view.findViewById(R.id.chipFall);
        chipWinter    = view.findViewById(R.id.chipWinter);

        // Longevity chips
        chipLongevityAll      = view.findViewById(R.id.chipLongevityAll);
        chipLongevityModerate = view.findViewById(R.id.chipLongevityModerate);
        chipLongevityLong     = view.findViewById(R.id.chipLongevityLong);
        chipLongevityVeryLong = view.findViewById(R.id.chipLongevityVeryLong);

        // Sillage chips
        chipSillageAll      = view.findViewById(R.id.chipSillageAll);
        chipSillageSoft     = view.findViewById(R.id.chipSillageSoft);
        chipSillageModerate = view.findViewById(R.id.chipSillageModerate);
        chipSillageStrong   = view.findViewById(R.id.chipSillageStrong);

        rvResults.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new SearchAdapter(displayList, compareList,
                this::onFragranceTap, this::onFragranceLongPress);
        rvResults.setAdapter(adapter);

        // Search
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int i1, int i2) {}
            @Override public void onTextChanged(CharSequence s, int i, int i1, int i2) {
                currentQuery = s.toString().toLowerCase().trim();
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Gender filter
        chipGenderAll.setOnClickListener(v -> { selectedGender = null;
            setChipSelected(chipGenderAll, chipMale, chipFemale, chipUnisex);
            applyFilters(); });
        chipMale.setOnClickListener(v -> { selectedGender = "male";
            setChipSelected(chipMale, chipGenderAll, chipFemale, chipUnisex);
            applyFilters(); });
        chipFemale.setOnClickListener(v -> { selectedGender = "female";
            setChipSelected(chipFemale, chipGenderAll, chipMale, chipUnisex);
            applyFilters(); });
        chipUnisex.setOnClickListener(v -> { selectedGender = "unisex";
            setChipSelected(chipUnisex, chipGenderAll, chipMale, chipFemale);
            applyFilters(); });

        // Season filter
        chipSeasonAll.setOnClickListener(v -> { selectedSeason = null;
            setChipSelected(chipSeasonAll, chipSpring, chipSummer, chipFall, chipWinter);
            applyFilters(); });
        chipSpring.setOnClickListener(v -> { selectedSeason = "spring";
            setChipSelected(chipSpring, chipSeasonAll, chipSummer, chipFall, chipWinter);
            applyFilters(); });
        chipSummer.setOnClickListener(v -> { selectedSeason = "summer";
            setChipSelected(chipSummer, chipSeasonAll, chipSpring, chipFall, chipWinter);
            applyFilters(); });
        chipFall.setOnClickListener(v -> { selectedSeason = "fall";
            setChipSelected(chipFall, chipSeasonAll, chipSpring, chipSummer, chipWinter);
            applyFilters(); });
        chipWinter.setOnClickListener(v -> { selectedSeason = "winter";
            setChipSelected(chipWinter, chipSeasonAll, chipSpring, chipSummer, chipFall);
            applyFilters(); });

        // Longevity filter
        chipLongevityAll.setOnClickListener(v -> { selectedLongevity = null;
            setChipSelected(chipLongevityAll, chipLongevityModerate,
                    chipLongevityLong, chipLongevityVeryLong);
            applyFilters(); });
        chipLongevityModerate.setOnClickListener(v -> { selectedLongevity = "moderate";
            setChipSelected(chipLongevityModerate, chipLongevityAll,
                    chipLongevityLong, chipLongevityVeryLong);
            applyFilters(); });
        chipLongevityLong.setOnClickListener(v -> { selectedLongevity = "long lasting";
            setChipSelected(chipLongevityLong, chipLongevityAll,
                    chipLongevityModerate, chipLongevityVeryLong);
            applyFilters(); });
        chipLongevityVeryLong.setOnClickListener(v -> {
            selectedLongevity = "very long lasting";
            setChipSelected(chipLongevityVeryLong, chipLongevityAll,
                    chipLongevityModerate, chipLongevityLong);
            applyFilters(); });

        // Sillage filter
        chipSillageAll.setOnClickListener(v -> { selectedSillage = null;
            setChipSelected(chipSillageAll, chipSillageSoft,
                    chipSillageModerate, chipSillageStrong);
            applyFilters(); });
        chipSillageSoft.setOnClickListener(v -> { selectedSillage = "soft";
            setChipSelected(chipSillageSoft, chipSillageAll,
                    chipSillageModerate, chipSillageStrong);
            applyFilters(); });
        chipSillageModerate.setOnClickListener(v -> { selectedSillage = "moderate";
            setChipSelected(chipSillageModerate, chipSillageAll,
                    chipSillageSoft, chipSillageStrong);
            applyFilters(); });
        chipSillageStrong.setOnClickListener(v -> { selectedSillage = "strong";
            setChipSelected(chipSillageStrong, chipSillageAll,
                    chipSillageSoft, chipSillageModerate);
            applyFilters(); });

        // Compare FAB
        fabCompare.setVisibility(View.VISIBLE);
        tvCompareCount.setText("0");
// Click on inner FAB button, not the FrameLayout
        fabCompare.setOnClickListener(v -> openCompare());

        loadCollection();
        loadAllFragrances();
    }

    // ── Data ──────────────────────────────────────────────────────

    private void loadAllFragrances() {
        db.collection("fragrances")
                .get()
                .addOnSuccessListener(snapshots -> {
                    allFragrances.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Map<String, Object> data = new HashMap<>(doc.getData());
                        data.put("docId", doc.getId());
                        allFragrances.add(data);
                    }
                    applyFilters();
                })
                .addOnFailureListener(e ->
                        android.util.Log.e("SEARCH", "Load failed: " + e.getMessage()));
    }

    private void loadCollection() {
        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();
        db.collection("users").document(uid).collection("collection")
                .get()
                .addOnSuccessListener(snapshots -> {
                    collectionItems.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        collectionItems.add(doc.getData());
                    }
                    adapter.setCollectionItems(collectionItems);
                });
    }

    // ── Filtering ─────────────────────────────────────────────────

    private void applyFilters() {
        displayList.clear();

        for (Map<String, Object> item : allFragrances) {
            if (!matchesQuery(item))    continue;
            if (!matchesGender(item))   continue;
            if (!matchesSeason(item))   continue;
            if (!matchesLongevity(item)) continue;
            if (!matchesSillage(item))  continue;
            displayList.add(item);
        }

        adapter.notifyDataSetChanged();
        tvResultCount.setText(displayList.size() + " fragrances");
        boolean isEmpty = displayList.isEmpty();
        emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvResults.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private boolean matchesQuery(Map<String, Object> item) {
        if (currentQuery.isEmpty()) return true;
        String name  = str(item, "name").toLowerCase();
        String brand = str(item, "brand").toLowerCase();
        String perfumer = str(item, "perfumers").toLowerCase();
        String accords  = item.containsKey("mainAccords") ?
                item.get("mainAccords").toString().toLowerCase() : "";
        String notes = item.containsKey("notes") ?
                item.get("notes").toString().toLowerCase() : "";
        return name.contains(currentQuery) || brand.contains(currentQuery)
                || perfumer.contains(currentQuery) || accords.contains(currentQuery)
                || notes.contains(currentQuery);
    }

    private boolean matchesGender(Map<String, Object> item) {
        if (selectedGender == null) return true;
        return str(item, "gender").toLowerCase().contains(selectedGender);
    }

    private boolean matchesSeason(Map<String, Object> item) {
        if (selectedSeason == null) return true;
        Object seasons = item.get("seasonRanking");
        if (!(seasons instanceof List)) return false;
        return seasons.toString().toLowerCase().contains(selectedSeason);
    }

    private boolean matchesLongevity(Map<String, Object> item) {
        if (selectedLongevity == null) return true;
        return str(item, "longevity").toLowerCase().contains(selectedLongevity);
    }

    private boolean matchesSillage(Map<String, Object> item) {
        if (selectedSillage == null) return true;
        return str(item, "sillage").toLowerCase().contains(selectedSillage);
    }

    private String str(Map<String, Object> item, String key) {
        Object val = item.get(key);
        return val != null ? String.valueOf(val) : "";
    }

    // ── Interactions ──────────────────────────────────────────────

    private void onFragranceTap(Map<String, Object> item) {
        Intent intent = new Intent(getActivity(), FragranceDetailActivity.class);
        intent.putExtra("fragrance", new HashMap<>(item));
        startActivity(intent);
    }

    private void onFragranceLongPress(Map<String, Object> item) {
        String name = (String) item.get("name");
        boolean alreadyAdded = compareList.stream()
                .anyMatch(i -> name.equals(i.get("name")));

        if (alreadyAdded) {
            compareList.removeIf(i -> name.equals(i.get("name")));
            Toast.makeText(getContext(), name + " removed from compare",
                    Toast.LENGTH_SHORT).show();
        } else {
            if (compareList.size() >= 2) {
                Toast.makeText(getContext(), "You can only compare 2 fragrances",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            compareList.add(item);
            Toast.makeText(getContext(), name + " added to compare",
                    Toast.LENGTH_SHORT).show();
        }

        adapter.notifyDataSetChanged();
        updateCompareFab();
    }

    private void updateCompareFab() {
        if (compareList.isEmpty()) {
            fabCompare.setVisibility(View.GONE);
        } else {
            fabCompare.setVisibility(View.VISIBLE);
            tvCompareCount.setText(String.valueOf(compareList.size()));
        }
    }

    private void openCompare() {
        if (compareList.size() < 2) {
            Toast.makeText(getContext(),
                    "Long press 2 fragrances to compare", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(getActivity(), CompareActivity.class);
        intent.putExtra("fragrance1", new HashMap<>(compareList.get(0)));
        intent.putExtra("fragrance2", new HashMap<>(compareList.get(1)));
        startActivity(intent);
    }

    // ── Chip helper ───────────────────────────────────────────────

    private void setChipSelected(TextView selected, TextView... others) {
        selected.setBackgroundResource(R.drawable.chip_selected);
        selected.setTextColor(0xFF111111);
        for (TextView other : others) {
            other.setBackgroundResource(R.drawable.chip_unselected);
            other.setTextColor(0xFFC9A96E);
        }
    }

    // ── Adapter ───────────────────────────────────────────────────

    static class SearchAdapter extends RecyclerView.Adapter<SearchAdapter.VH> {

        interface OnTap      { void onTap(Map<String, Object> item); }
        interface OnLongPress { void onLongPress(Map<String, Object> item); }

        private final List<Map<String, Object>> items;
        private final List<Map<String, Object>> compareList;
        private List<Map<String, Object>> collectionItems = new ArrayList<>();
        private final OnTap tapListener;
        private final OnLongPress longPressListener;

        SearchAdapter(List<Map<String, Object>> items,
                      List<Map<String, Object>> compareList,
                      OnTap tap, OnLongPress longPress) {
            this.items            = items;
            this.compareList      = compareList;
            this.tapListener      = tap;
            this.longPressListener = longPress;
        }

        void setCollectionItems(List<Map<String, Object>> items) {
            this.collectionItems = items;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_search_result, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Map<String, Object> item = items.get(position);
            String name  = (String) item.get("name");
            String brand = (String) item.get("brand");

            holder.tvName.setText(name);
            holder.tvBrand.setText(brand);

            // Accords
            Object accordsObj = item.get("mainAccords");
            if (accordsObj instanceof List) {
                List<String> accords = (List<String>) accordsObj;
                holder.tvAccords.setText(String.join(" · ",
                        accords.subList(0, Math.min(3, accords.size()))));
            }

            // Image
            String imageUrl = (String) item.get("imageUrl");
            if (imageUrl != null && !imageUrl.isEmpty()) {
                if (imageUrl.endsWith(".jpg"))
                    imageUrl = imageUrl.replace(".jpg", ".webp");
                Glide.with(holder.itemView.getContext())
                        .load(imageUrl).into(holder.ivBottle);
            }

            // Longevity + Sillage
            String longevity = (String) item.get("longevity");
            String sillage   = (String) item.get("sillage");
            if (longevity != null && sillage != null) {
                holder.tvPerformance.setText(longevity + " · " + sillage);
                holder.tvPerformance.setVisibility(View.VISIBLE);
            } else {
                holder.tvPerformance.setVisibility(View.GONE);
            }

            // Similar to owned badge
            String similarTo = findSimilarOwned(item);
            if (similarTo != null) {
                holder.tvSimilarBadge.setVisibility(View.VISIBLE);
                holder.tvSimilarBadge.setText("≈ Similar to " + similarTo);
            } else {
                holder.tvSimilarBadge.setVisibility(View.GONE);
            }

            // Compare selected highlight
            boolean isSelected = compareList.stream()
                    .anyMatch(i -> name.equals(i.get("name")));
            holder.itemView.setActivated(isSelected);
            holder.viewCompareHighlight.setVisibility(
                    isSelected ? View.VISIBLE : View.GONE);

            holder.itemView.setOnClickListener(v -> tapListener.onTap(item));
            holder.itemView.setOnLongClickListener(v -> {
                longPressListener.onLongPress(item);
                return true;
            });
        }

        private String findSimilarOwned(Map<String, Object> item) {
            Object itemAccordsObj = item.get("mainAccords");
            if (!(itemAccordsObj instanceof List)) return null;
            List<String> itemAccords = (List<String>) itemAccordsObj;

            for (Map<String, Object> owned : collectionItems) {
                Object ownedAccordsObj = owned.get("mainAccords");
                if (!(ownedAccordsObj instanceof List)) continue;
                List<String> ownedAccords = (List<String>) ownedAccordsObj;
                int matches = 0;
                for (String ia : itemAccords)
                    for (String oa : ownedAccords)
                        if (ia.equalsIgnoreCase(oa)) matches++;
                if (matches >= 2) return (String) owned.get("name");
            }
            return null;
        }

        @Override public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvBrand, tvAccords, tvPerformance, tvSimilarBadge;
            ImageView ivBottle;
            View viewCompareHighlight;

            VH(View v) {
                super(v);
                tvName             = v.findViewById(R.id.tvName);
                tvBrand            = v.findViewById(R.id.tvBrand);
                tvAccords          = v.findViewById(R.id.tvAccords);
                tvPerformance      = v.findViewById(R.id.tvPerformance);
                tvSimilarBadge     = v.findViewById(R.id.tvSimilarBadge);
                ivBottle           = v.findViewById(R.id.ivBottle);
                viewCompareHighlight = v.findViewById(R.id.viewCompareHighlight);
            }
        }
    }
}