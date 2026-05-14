package com.joecode.fragrancevault;

import android.content.Context;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class StatsFragment extends Fragment {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private TextView tvTotalCount, tvTotalValue;
    private TextView tvFullBottleCount, tvSampleCount, tvDecantCount;
    private TextView tvScentPersonality;
    private LinearLayout accordsContainer;
    private TextView tvHousesSubtitle;
    private LinearLayout housesContainer;
    private TextView tvAvgLongevity, tvAvgSillage;
    private LinearLayout genderContainer, concentrationContainer, seasonContainer;
    private TextView tvLoading;
    private LinearLayout statsContent;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();

        tvTotalCount        = view.findViewById(R.id.tvTotalCount);
        tvTotalValue        = view.findViewById(R.id.tvTotalValue);
        tvFullBottleCount   = view.findViewById(R.id.tvFullBottleCount);
        tvSampleCount       = view.findViewById(R.id.tvSampleCount);
        tvDecantCount       = view.findViewById(R.id.tvDecantCount);
        tvScentPersonality  = view.findViewById(R.id.tvScentPersonality);
        accordsContainer    = view.findViewById(R.id.accordsContainer);
        tvHousesSubtitle    = view.findViewById(R.id.tvHousesSubtitle);
        housesContainer     = view.findViewById(R.id.housesContainer);
        tvAvgLongevity      = view.findViewById(R.id.tvAvgLongevity);
        tvAvgSillage        = view.findViewById(R.id.tvAvgSillage);
        genderContainer     = view.findViewById(R.id.genderContainer);
        concentrationContainer = view.findViewById(R.id.concentrationContainer);
        seasonContainer     = view.findViewById(R.id.seasonContainer);
        tvLoading           = view.findViewById(R.id.tvLoading);
        statsContent        = view.findViewById(R.id.statsContent);

        loadStats();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        if (auth.getCurrentUser() == null) {
            tvLoading.setText("Sign in to see your stats");
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        db.collection("users").document(uid).collection("collection")
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (!isAdded()) return;
                    List<Map<String, Object>> items = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        items.add(doc.getData());
                    }
                    buildStats(items);
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    tvLoading.setText("Could not load stats");
                });
    }

    private void buildStats(List<Map<String, Object>> items) {
        if (items.isEmpty()) {
            tvLoading.setText("Add fragrances to see your stats");
            return;
        }

        tvLoading.setVisibility(View.GONE);
        statsContent.setVisibility(View.VISIBLE);

        // ── Collection Snapshot ──────────────────────────────────────
        int total = items.size();
        double totalValue = 0;
        int fullBottles = 0, samples = 0, decants = 0;

        for (Map<String, Object> item : items) {
            Object price = item.get("price");
            if (price instanceof Number) totalValue += ((Number) price).doubleValue();

            String type = strVal(item.get("type"));
            if ("full_bottle".equals(type)) fullBottles++;
            else if ("sample".equals(type)) samples++;
            else if ("decant".equals(type)) decants++;
            else fullBottles++; // treat unknown as full bottle
        }

        tvTotalCount.setText(String.valueOf(total));
        tvTotalValue.setText(String.format(Locale.getDefault(), "$%.0f", totalValue));
        tvFullBottleCount.setText(String.valueOf(fullBottles));
        tvSampleCount.setText(String.valueOf(samples));
        tvDecantCount.setText(String.valueOf(decants));

        // ── Scent DNA / Accords ──────────────────────────────────────
        Map<String, Integer> accordCounts = new LinkedHashMap<>();
        for (Map<String, Object> item : items) {
            Object obj = item.get("mainAccords");
            if (obj instanceof List) {
                for (Object a : (List<?>) obj) {
                    if (a instanceof String) {
                        String accord = ((String) a).trim();
                        accordCounts.put(accord, accordCounts.getOrDefault(accord, 0) + 1);
                    }
                }
            }
        }
        List<Map.Entry<String, Integer>> sortedAccords = new ArrayList<>(accordCounts.entrySet());
        sortedAccords.sort((x, y) -> y.getValue() - x.getValue());

        accordsContainer.removeAllViews();
        int shown = Math.min(5, sortedAccords.size());
        for (int i = 0; i < shown; i++) {
            Map.Entry<String, Integer> entry = sortedAccords.get(i);
            addAccordRow(accordsContainer, i + 1, entry.getKey(), entry.getValue(), total);
        }

        if (!sortedAccords.isEmpty()) {
            String top = sortedAccords.get(0).getKey();
            tvScentPersonality.setText("Your top note is " + top + " — it appears in " +
                    sortedAccords.get(0).getValue() + " of your fragrances");
        }

        // ── Houses ───────────────────────────────────────────────────
        Map<String, Integer> brandCounts = new LinkedHashMap<>();
        for (Map<String, Object> item : items) {
            String brand = strVal(item.get("brand"));
            if (brand != null && !brand.isEmpty()) {
                brandCounts.put(brand, brandCounts.getOrDefault(brand, 0) + 1);
            }
        }
        List<Map.Entry<String, Integer>> sortedBrands = new ArrayList<>(brandCounts.entrySet());
        sortedBrands.sort((x, y) -> y.getValue() - x.getValue());

        tvHousesSubtitle.setText(brandCounts.size() + " unique houses in your collection");

        housesContainer.removeAllViews();
        int housesShown = Math.min(5, sortedBrands.size());
        for (int i = 0; i < housesShown; i++) {
            Map.Entry<String, Integer> entry = sortedBrands.get(i);
            addBarRow(housesContainer, entry.getKey(),
                    entry.getValue(), total, "#C9A96E");
        }

        // ── Performance ──────────────────────────────────────────────
        double longevitySum = 0; int longevityCount = 0;
        double sillageSum   = 0; int sillageCount   = 0;

        for (Map<String, Object> item : items) {
            double l = longevityScore(strVal(item.get("longevity")));
            if (l > 0) { longevitySum += l; longevityCount++; }
            double s = sillageScore(strVal(item.get("sillage")));
            if (s > 0) { sillageSum += s; sillageCount++; }
        }

        tvAvgLongevity.setText(longevityCount > 0
                ? longevityLabel(longevitySum / longevityCount) : "—");
        tvAvgSillage.setText(sillageCount > 0
                ? sillageLabel(sillageSum / sillageCount) : "—");

        // ── Gender ───────────────────────────────────────────────────
        Map<String, Integer> genderCounts = new LinkedHashMap<>();
        for (Map<String, Object> item : items) {
            String g = strVal(item.get("gender"));
            if (g != null && !g.isEmpty()) {
                String key = capitalize(g);
                genderCounts.put(key, genderCounts.getOrDefault(key, 0) + 1);
            }
        }
        genderContainer.removeAllViews();
        for (Map.Entry<String, Integer> e : sortByValue(genderCounts)) {
            addStatChip(genderContainer, e.getKey(), e.getValue(), total);
        }

        // ── Concentration ────────────────────────────────────────────
        Map<String, Integer> concCounts = new LinkedHashMap<>();
        for (Map<String, Object> item : items) {
            String c = strVal(item.get("oilType"));
            if (c != null && !c.isEmpty()) {
                concCounts.put(c.toUpperCase(Locale.ROOT),
                        concCounts.getOrDefault(c.toUpperCase(Locale.ROOT), 0) + 1);
            }
        }
        concentrationContainer.removeAllViews();
        for (Map.Entry<String, Integer> e : sortByValue(concCounts)) {
            addBarRow(concentrationContainer, e.getKey(), e.getValue(), total, "#FFFFFF");
        }

        // ── Seasonal ─────────────────────────────────────────────────
        Map<String, Double> seasonScores = new LinkedHashMap<>();
        String[] seasons = {"Spring", "Summer", "Fall", "Winter"};
        for (String s : seasons) seasonScores.put(s, 0.0);

        for (Map<String, Object> item : items) {
            Object obj = item.get("seasonRanking");
            if (obj instanceof List) {
                for (Object entry : (List<?>) obj) {
                    if (entry instanceof Map) {
                        Map<?, ?> m = (Map<?, ?>) entry;
                        Object nameObj = m.get("name");
                        Object scoreObj = m.get("score");
                        if (nameObj instanceof String && scoreObj instanceof Number) {
                            String name = capitalize((String) nameObj);
                            double score = ((Number) scoreObj).doubleValue();
                            if (seasonScores.containsKey(name)) {
                                seasonScores.put(name, seasonScores.get(name) + score);
                            }
                        }
                    }
                }
            }
        }

        seasonContainer.removeAllViews();
        double maxSeason = 0;
        for (double v : seasonScores.values()) if (v > maxSeason) maxSeason = v;

        String dominantSeason = null;
        for (Map.Entry<String, Double> e : seasonScores.entrySet()) {
            if (e.getValue() == maxSeason && maxSeason > 0) dominantSeason = e.getKey();
        }
        for (String s : seasons) {
            double score = seasonScores.getOrDefault(s, 0.0);
            boolean isDominant = s.equals(dominantSeason);
            addSeasonBlock(seasonContainer, s, score, maxSeason, isDominant);
        }
    }

    // ── UI helpers ───────────────────────────────────────────────────

    private void addAccordRow(LinearLayout parent, int rank,
                               String name, int count, int total) {
        Context ctx = getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = dp(12);
        row.setLayoutParams(rowParams);

        TextView tvRank = new TextView(ctx);
        tvRank.setText(String.valueOf(rank));
        tvRank.setTextColor(0xFF888888);
        tvRank.setTextSize(13);
        tvRank.setMinWidth(dp(24));
        row.addView(tvRank);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView tvName = new TextView(ctx);
        tvName.setText(name);
        tvName.setTextColor(0xFFFFFFFF);
        tvName.setTextSize(14);
        col.addView(tvName);

        View bar = new View(ctx);
        int pct = total > 0 ? (int) ((count * 100f) / total) : 0;
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                (int) (getResources().getDisplayMetrics().widthPixels * pct / 130f), dp(3));
        barParams.topMargin = dp(4);
        bar.setLayoutParams(barParams);
        bar.setBackgroundColor(0xFFC9A96E);
        col.addView(bar);

        row.addView(col);

        TextView tvPct = new TextView(ctx);
        tvPct.setText(count + "×");
        tvPct.setTextColor(0xFF888888);
        tvPct.setTextSize(12);
        tvPct.setPadding(dp(8), 0, 0, 0);
        row.addView(tvPct);

        parent.addView(row);
    }

    private void addBarRow(LinearLayout parent, String label,
                            int count, int total, String colorHex) {
        Context ctx = getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = dp(12);
        row.setLayoutParams(rowParams);

        TextView tvLabel = new TextView(ctx);
        tvLabel.setText(label);
        tvLabel.setTextColor(0xFFFFFFFF);
        tvLabel.setTextSize(13);
        tvLabel.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(tvLabel);

        TextView tvCount = new TextView(ctx);
        tvCount.setText(count + (count == 1 ? " bottle" : " bottles"));
        tvCount.setTextColor(android.graphics.Color.parseColor(colorHex));
        tvCount.setTextSize(13);
        tvCount.setTypeface(null, android.graphics.Typeface.BOLD);
        row.addView(tvCount);

        parent.addView(row);
    }

    private void addStatChip(LinearLayout parent, String label, int count, int total) {
        Context ctx = getContext();
        int pct = total > 0 ? Math.round(count * 100f / total) : 0;

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        col.setLayoutParams(params);

        TextView tvPct = new TextView(ctx);
        tvPct.setText(pct + "%");
        tvPct.setTextColor(0xFFFFFFFF);
        tvPct.setTextSize(22);
        tvPct.setTypeface(null, android.graphics.Typeface.BOLD);
        tvPct.setGravity(android.view.Gravity.CENTER);
        col.addView(tvPct);

        TextView tvLabel = new TextView(ctx);
        tvLabel.setText(label);
        tvLabel.setTextColor(0xFF888888);
        tvLabel.setTextSize(11);
        tvLabel.setGravity(android.view.Gravity.CENTER);
        col.addView(tvLabel);

        parent.addView(col);
    }

    private void addSeasonBlock(LinearLayout parent, String season,
                                 double score, double maxScore, boolean isDominant) {
        Context ctx = getContext();
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        col.setLayoutParams(params);

        String emoji = seasonEmoji(season);
        TextView tvEmoji = new TextView(ctx);
        tvEmoji.setText(emoji);
        tvEmoji.setTextSize(24);
        tvEmoji.setGravity(android.view.Gravity.CENTER);
        col.addView(tvEmoji);

        TextView tvName = new TextView(ctx);
        tvName.setText(season);
        tvName.setTextColor(isDominant ? 0xFFC9A96E : 0xFF888888);
        tvName.setTextSize(11);
        tvName.setGravity(android.view.Gravity.CENTER);
        tvName.setTypeface(null, isDominant ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        col.addView(tvName);

        if (isDominant) {
            TextView badge = new TextView(ctx);
            badge.setText("dominant");
            badge.setTextColor(0xFFC9A96E);
            badge.setTextSize(9);
            badge.setGravity(android.view.Gravity.CENTER);
            col.addView(badge);
        }

        parent.addView(col);
    }

    // ── Data helpers ─────────────────────────────────────────────────

    private static String strVal(Object o) {
        return (o instanceof String) ? (String) o : null;
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1).toLowerCase(Locale.ROOT);
    }

    private static double longevityScore(String l) {
        if (l == null) return 0;
        switch (l.toLowerCase(Locale.ROOT)) {
            case "poor":         return 1;
            case "weak":         return 1.5;
            case "moderate":     return 2;
            case "good":         return 3;
            case "long lasting": return 4;
            case "eternal":      return 5;
            default:             return 0;
        }
    }

    private static String longevityLabel(double avg) {
        if (avg >= 4.5) return "Eternal";
        if (avg >= 3.5) return "Long Lasting";
        if (avg >= 2.5) return "Good";
        if (avg >= 1.5) return "Moderate";
        return "Poor";
    }

    private static double sillageScore(String s) {
        if (s == null) return 0;
        switch (s.toLowerCase(Locale.ROOT)) {
            case "intimate": return 1;
            case "moderate": return 2;
            case "strong":   return 3;
            case "enormous": return 4;
            default:         return 0;
        }
    }

    private static String sillageLabel(double avg) {
        if (avg >= 3.5) return "Enormous";
        if (avg >= 2.5) return "Strong";
        if (avg >= 1.5) return "Moderate";
        return "Intimate";
    }

    private static String seasonEmoji(String s) {
        switch (s) {
            case "Spring": return "🌸";
            case "Summer": return "☀️";
            case "Fall":   return "🍂";
            case "Winter": return "❄️";
            default:       return "🌍";
        }
    }

    private static List<Map.Entry<String, Integer>> sortByValue(Map<String, Integer> map) {
        List<Map.Entry<String, Integer>> list = new ArrayList<>(map.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        return list;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
