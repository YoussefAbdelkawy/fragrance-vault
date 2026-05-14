package com.joecode.fragrancevault;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import java.util.*;

public class CompareActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_compare);

        Map<String, Object> f1 = (HashMap<String, Object>)
                getIntent().getSerializableExtra("fragrance1");
        Map<String, Object> f2 = (HashMap<String, Object>)
                getIntent().getSerializableExtra("fragrance2");

        if (f1 == null || f2 == null) { finish(); return; }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Names and brands
        setText(R.id.tvName1,  (String) f1.get("name"));
        setText(R.id.tvBrand1, (String) f1.get("brand"));
        setText(R.id.tvName2,  (String) f2.get("name"));
        setText(R.id.tvBrand2, (String) f2.get("brand"));

        // Images
        loadImage(R.id.ivBottle1, (String) f1.get("imageUrl"));
        loadImage(R.id.ivBottle2, (String) f2.get("imageUrl"));

        // Compare rows using included layouts
        setRowValues(R.id.rowLongevity,
                str(f1, "longevity"), str(f2, "longevity"), false, false);
        setRowValues(R.id.rowSillage,
                str(f1, "sillage"), str(f2, "sillage"), false, false);
        setRowValues(R.id.rowGender,
                str(f1, "gender"), str(f2, "gender"), false, false);
        setRowValues(R.id.rowOilType,
                str(f1, "oilType"), str(f2, "oilType"), false, false);

        // Price — lower wins
        comparePriceRow(f1, f2);

        // Blind buy score — higher wins
        compareScoreRow(f1, f2);

        // Notes
        setText(R.id.tvTopNotes1,    extractNotes(f1, "Top"));
        setText(R.id.tvTopNotes2,    extractNotes(f2, "Top"));
        setText(R.id.tvMiddleNotes1, extractNotes(f1, "Middle"));
        setText(R.id.tvMiddleNotes2, extractNotes(f2, "Middle"));
        setText(R.id.tvBaseNotes1,   extractNotes(f1, "Base"));
        setText(R.id.tvBaseNotes2,   extractNotes(f2, "Base"));

        // Accords
        setText(R.id.tvAccords1, extractAccords(f1));
        setText(R.id.tvAccords2, extractAccords(f2));
    }

    // ── Row helpers ───────────────────────────────────────────────

    /**
     * Sets values in an included row layout.
     * winner1 = true means left side wins (highlight gold)
     * winner2 = true means right side wins (highlight gold)
     */
    private void setRowValues(int rowId, String val1, String val2,
                              boolean winner1, boolean winner2) {
        View row = findViewById(rowId);
        TextView tv1 = row.findViewById(R.id.tvValue1);
        TextView tv2 = row.findViewById(R.id.tvValue2);

        tv1.setText(val1 == null || val1.isEmpty() ? "—" : val1);
        tv2.setText(val2 == null || val2.isEmpty() ? "—" : val2);

        if (winner1) {
            tv1.setTextColor(0xFFC9A96E);
            tv1.setTypeface(null, android.graphics.Typeface.BOLD);
        } else {
            tv1.setTextColor(0xFFFFFFFF);
            tv1.setTypeface(null, android.graphics.Typeface.NORMAL);
        }

        if (winner2) {
            tv2.setTextColor(0xFFC9A96E);
            tv2.setTypeface(null, android.graphics.Typeface.BOLD);
        } else {
            tv2.setTextColor(0xFFFFFFFF);
            tv2.setTypeface(null, android.graphics.Typeface.NORMAL);
        }
    }

    private void comparePriceRow(Map<String, Object> f1, Map<String, Object> f2) {
        Object p1 = f1.get("price");
        Object p2 = f2.get("price");

        String s1 = p1 instanceof Number ?
                String.format(Locale.getDefault(), "$%.0f",
                        ((Number) p1).doubleValue()) : "—";
        String s2 = p2 instanceof Number ?
                String.format(Locale.getDefault(), "$%.0f",
                        ((Number) p2).doubleValue()) : "—";

        boolean winner1 = false, winner2 = false;
        if (p1 instanceof Number && p2 instanceof Number) {
            double d1 = ((Number) p1).doubleValue();
            double d2 = ((Number) p2).doubleValue();
            if (d1 < d2) winner1 = true;      // lower price wins
            else if (d2 < d1) winner2 = true;
        }

        setRowValues(R.id.rowPrice, s1, s2, winner1, winner2);
    }

    private void compareScoreRow(Map<String, Object> f1, Map<String, Object> f2) {
        Object s1 = f1.get("blindBuyScore");
        Object s2 = f2.get("blindBuyScore");

        String str1 = s1 instanceof Number ?
                String.format(Locale.getDefault(), "%.0f/10",
                        ((Number) s1).doubleValue()) : "—";
        String str2 = s2 instanceof Number ?
                String.format(Locale.getDefault(), "%.0f/10",
                        ((Number) s2).doubleValue()) : "—";

        boolean winner1 = false, winner2 = false;
        if (s1 instanceof Number && s2 instanceof Number) {
            double d1 = ((Number) s1).doubleValue();
            double d2 = ((Number) s2).doubleValue();
            if (d1 > d2) winner1 = true;      // higher score wins
            else if (d2 > d1) winner2 = true;
        }

        setRowValues(R.id.rowBlindBuy, str1, str2, winner1, winner2);
    }

    // ── View helpers ──────────────────────────────────────────────

    private void setText(int id, String text) {
        ((TextView) findViewById(id)).setText(
                text != null && !text.isEmpty() ? text : "—");
    }

    private void loadImage(int id, String url) {
        if (url == null || url.isEmpty()) return;
        if (url.endsWith(".jpg")) url = url.replace(".jpg", ".webp");
        Glide.with(this).load(url).into((ImageView) findViewById(id));
    }

    private String str(Map<String, Object> item, String key) {
        Object val = item.get(key);
        return val != null ? String.valueOf(val) : "";
    }

    private String extractNotes(Map<String, Object> item, String type) {
        Object notesObj = item.get("notes");
        if (!(notesObj instanceof Map)) return "—";
        Map<String, Object> notes = (Map<String, Object>) notesObj;
        Object tier = notes.get(type);
        if (!(tier instanceof List)) return "—";
        List<Map<String, Object>> list = (List<Map<String, Object>>) tier;
        List<String> names = new ArrayList<>();
        for (Map<String, Object> note : list) {
            Object name = note.get("name");
            if (name != null) names.add(String.valueOf(name));
        }
        return names.isEmpty() ? "—" : String.join(", ", names);
    }

    private String extractAccords(Map<String, Object> item) {
        Object obj = item.get("mainAccords");
        if (!(obj instanceof List)) return "—";
        return String.join(", ", (List<String>) obj);
    }
}