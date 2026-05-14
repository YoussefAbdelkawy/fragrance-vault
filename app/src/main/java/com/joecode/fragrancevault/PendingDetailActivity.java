package com.joecode.fragrancevault;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.*;

public class PendingDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private Map<String, Object> fragrance;
    private String docId;

    private TextInputEditText etName, etBrand, etYear, etPerfumer,
            etCountry, etPrice, etTopNotes, etMiddleNotes, etBaseNotes, etAccords;
    private TextView chipUnisex, chipMale, chipFemale;
    private TextView chipEDP, chipEDT, chipPerfume, chipEDC;
    private TextView chipLongevityPoor, chipLongevityModerate,
            chipLongevityLong, chipLongevityVeryLong;
    private TextView chipSillageIntimate, chipSillageSoft,
            chipSillageModerate, chipSillageStrong;

    private String selectedGender, selectedOilType, selectedLongevity, selectedSillage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pending_detail);

        db = FirebaseFirestore.getInstance();
        fragrance = (HashMap<String, Object>) getIntent().getSerializableExtra("fragrance");
        if (fragrance == null) { finish(); return; }
        docId = (String) fragrance.get("docId");

        bindViews();
        populateFields();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnApprove).setOnClickListener(v -> approve());
        findViewById(R.id.btnReject).setOnClickListener(v -> confirmReject());
    }

    private void bindViews() {
        etName        = findViewById(R.id.etName);
        etBrand       = findViewById(R.id.etBrand);
        etYear        = findViewById(R.id.etYear);
        etPerfumer    = findViewById(R.id.etPerfumer);
        etCountry     = findViewById(R.id.etCountry);
        etPrice       = findViewById(R.id.etPrice);
        etTopNotes    = findViewById(R.id.etTopNotes);
        etMiddleNotes = findViewById(R.id.etMiddleNotes);
        etBaseNotes   = findViewById(R.id.etBaseNotes);
        etAccords     = findViewById(R.id.etAccords);

        chipUnisex = findViewById(R.id.chipUnisex);
        chipMale   = findViewById(R.id.chipMale);
        chipFemale = findViewById(R.id.chipFemale);
        chipUnisex.setOnClickListener(v -> setGenderChip("Unisex"));
        chipMale.setOnClickListener(v -> setGenderChip("Male"));
        chipFemale.setOnClickListener(v -> setGenderChip("Female"));

        chipEDP     = findViewById(R.id.chipEDP);
        chipEDT     = findViewById(R.id.chipEDT);
        chipPerfume = findViewById(R.id.chipPerfume);
        chipEDC     = findViewById(R.id.chipEDC);
        chipEDP.setOnClickListener(v -> setOilChip("EDP"));
        chipEDT.setOnClickListener(v -> setOilChip("EDT"));
        chipPerfume.setOnClickListener(v -> setOilChip("Perfume"));
        chipEDC.setOnClickListener(v -> setOilChip("EDC"));

        chipLongevityPoor     = findViewById(R.id.chipLongevityPoor);
        chipLongevityModerate = findViewById(R.id.chipLongevityModerate);
        chipLongevityLong     = findViewById(R.id.chipLongevityLong);
        chipLongevityVeryLong = findViewById(R.id.chipLongevityVeryLong);
        chipLongevityPoor.setOnClickListener(v -> setLongevityChip("Poor"));
        chipLongevityModerate.setOnClickListener(v -> setLongevityChip("Moderate"));
        chipLongevityLong.setOnClickListener(v -> setLongevityChip("Long lasting"));
        chipLongevityVeryLong.setOnClickListener(v -> setLongevityChip("Very long lasting"));

        chipSillageIntimate = findViewById(R.id.chipSillageIntimate);
        chipSillageSoft     = findViewById(R.id.chipSillageSoft);
        chipSillageModerate = findViewById(R.id.chipSillageModerate);
        chipSillageStrong   = findViewById(R.id.chipSillageStrong);
        chipSillageIntimate.setOnClickListener(v -> setSillageChip("Intimate"));
        chipSillageSoft.setOnClickListener(v -> setSillageChip("Soft"));
        chipSillageModerate.setOnClickListener(v -> setSillageChip("Moderate"));
        chipSillageStrong.setOnClickListener(v -> setSillageChip("Strong"));
    }

    private void populateFields() {
        etName.setText(str("name"));
        etBrand.setText(str("brand"));
        etYear.setText(str("year"));
        etPerfumer.setText(str("perfumers"));
        etCountry.setText(str("country"));
        Object price = fragrance.get("price");
        etPrice.setText(price != null ? String.valueOf(price) : "");

        setGenderChip(str("gender"));
        setOilChip(str("oilType"));
        setLongevityChip(str("longevity"));
        setSillageChip(str("sillage"));

        // Notes
        Object notesObj = fragrance.get("notes");
        if (notesObj instanceof Map) {
            Map<String, Object> notes = (Map<String, Object>) notesObj;
            etTopNotes.setText(extractNoteNames(notes.get("Top")));
            etMiddleNotes.setText(extractNoteNames(notes.get("Middle")));
            etBaseNotes.setText(extractNoteNames(notes.get("Base")));
        }

        // Accords
        Object accordsObj = fragrance.get("mainAccords");
        if (accordsObj instanceof List) {
            etAccords.setText(android.text.TextUtils.join(", ", (List<?>) accordsObj));
        }

        // Submitter info
        TextView tvSubmittedBy = findViewById(R.id.tvSubmittedBy);
        Object ts = fragrance.get("submittedAt");
        if (ts instanceof Long) {
            java.text.SimpleDateFormat sdf =
                    new java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.getDefault());
            tvSubmittedBy.setText("Submitted " + sdf.format(new java.util.Date((Long) ts))
                    + "\nUID: " + str("submittedBy"));
        }
    }

    // ── Approve ───────────────────────────────────────────────────

    private void approve() {
        // Build final document from current (possibly edited) field values
        Map<String, Object> approved = new HashMap<>();
        approved.put("name",        etName.getText().toString().trim());
        approved.put("brand",       etBrand.getText().toString().trim());
        approved.put("year",        etYear.getText().toString().trim());
        approved.put("perfumers",   etPerfumer.getText().toString().trim());
        approved.put("country",     etCountry.getText().toString().trim());
        approved.put("gender",      selectedGender);
        approved.put("oilType",     selectedOilType);
        approved.put("longevity",   selectedLongevity);
        approved.put("sillage",     selectedSillage);
        approved.put("submittedBy", fragrance.get("submittedBy"));
        approved.put("isCustom",    true);
        approved.put("approvedAt",  System.currentTimeMillis());

        try {
            approved.put("price", Double.parseDouble(etPrice.getText().toString().trim()));
        } catch (NumberFormatException e) {
            approved.put("price", 0);
        }

        // Notes
        Map<String, Object> notes = new HashMap<>();
        notes.put("Top",    parseNoteList(etTopNotes.getText().toString().trim()));
        notes.put("Middle", parseNoteList(etMiddleNotes.getText().toString().trim()));
        notes.put("Base",   parseNoteList(etBaseNotes.getText().toString().trim()));
        approved.put("notes", notes);
        approved.put("mainAccords", parseSimpleList(etAccords.getText().toString().trim()));

        // Write to public fragrances collection
        db.collection("fragrances")
                .add(approved)
                .addOnSuccessListener(ref -> {
                    // Delete from pending
                    db.collection("fragrances_pending").document(docId)
                            .delete()
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "✓ Approved and published", Toast.LENGTH_SHORT).show();
                                finish();
                            });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to approve", Toast.LENGTH_SHORT).show());
    }

    // ── Reject ────────────────────────────────────────────────────

    private void confirmReject() {
        TextInputEditText etReason = new TextInputEditText(this);
        etReason.setHint("Reason (optional)");
        etReason.setTextColor(0xFFFFFFFF);

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Reject Fragrance")
                .setMessage("This will permanently remove the submission.")
                .setView(etReason)
                .setPositiveButton("Reject", (d, w) -> {
                    String reason = etReason.getText().toString().trim();
                    reject(reason);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void reject(String reason) {
        // Move to rejected collection for record keeping
        Map<String, Object> rejected = new HashMap<>(fragrance);
        rejected.put("status",       "rejected");
        rejected.put("rejectedAt",   System.currentTimeMillis());
        rejected.put("rejectReason", reason);

        db.collection("fragrances_rejected")
                .add(rejected)
                .addOnSuccessListener(ref ->
                        db.collection("fragrances_pending").document(docId)
                                .delete()
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Rejected", Toast.LENGTH_SHORT).show();
                                    finish();
                                }))
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to reject", Toast.LENGTH_SHORT).show());
    }

    // ── Chip helpers ──────────────────────────────────────────────

    private void setGenderChip(String gender) {
        selectedGender = gender;
        applyChip(chipUnisex, "Unisex".equals(gender));
        applyChip(chipMale,   "Male".equals(gender));
        applyChip(chipFemale, "Female".equals(gender));
    }

    private void setOilChip(String type) {
        selectedOilType = type;
        applyChip(chipEDP,     "EDP".equals(type));
        applyChip(chipEDT,     "EDT".equals(type));
        applyChip(chipPerfume, "Perfume".equals(type));
        applyChip(chipEDC,     "EDC".equals(type));
    }

    private void setLongevityChip(String val) {
        selectedLongevity = val;
        applyChip(chipLongevityPoor,     "Poor".equals(val));
        applyChip(chipLongevityModerate, "Moderate".equals(val));
        applyChip(chipLongevityLong,     "Long lasting".equals(val));
        applyChip(chipLongevityVeryLong, "Very long lasting".equals(val));
    }

    private void setSillageChip(String val) {
        selectedSillage = val;
        applyChip(chipSillageIntimate, "Intimate".equals(val));
        applyChip(chipSillageSoft,     "Soft".equals(val));
        applyChip(chipSillageModerate, "Moderate".equals(val));
        applyChip(chipSillageStrong,   "Strong".equals(val));
    }

    private void applyChip(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.chip_selected : R.drawable.chip_unselected);
        chip.setTextColor(selected ? 0xFF111111 : 0xFFC9A96E);
    }

    // ── Helpers ───────────────────────────────────────────────────

    private String str(String key) {
        Object val = fragrance.get(key);
        return val != null ? String.valueOf(val) : "";
    }

    private String extractNoteNames(Object notesObj) {
        if (!(notesObj instanceof List)) return "";
        List<Map<String, Object>> notes = (List<Map<String, Object>>) notesObj;
        List<String> names = new ArrayList<>();
        for (Map<String, Object> note : notes) {
            Object name = note.get("name");
            if (name != null) names.add(String.valueOf(name));
        }
        return android.text.TextUtils.join(", ", names);
    }

    private List<Map<String, Object>> parseNoteList(String raw) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String s : raw.split(",")) {
            String t = s.trim();
            if (!t.isEmpty()) {
                Map<String, Object> m = new HashMap<>();
                m.put("name", t);
                result.add(m);
            }
        }
        return result;
    }

    private List<String> parseSimpleList(String raw) {
        List<String> result = new ArrayList<>();
        for (String s : raw.split(",")) {
            String t = s.trim();
            if (!t.isEmpty()) result.add(t);
        }
        return result;
    }
}