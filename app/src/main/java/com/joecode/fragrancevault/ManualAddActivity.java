package com.joecode.fragrancevault;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManualAddActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private TextView tvGenderError, tvOilTypeError;

    // Required fields + their layouts (for error display)
    private TextInputEditText etName, etBrand;
    private TextInputLayout tilName, tilBrand;

    // Optional fields + layouts
    private TextInputEditText etYear, etPerfumer, etCountry, etPrice;
    private TextInputLayout tilYear, tilPerfumer, tilCountry, tilPrice;
    private TextInputEditText etTopNotes, etMiddleNotes, etBaseNotes, etAccords;
    private TextInputLayout tilTopNotes, tilMiddleNotes, tilBaseNotes, tilAccords;

    // Chips
    private TextView chipUnisex, chipMale, chipFemale;
    private TextView chipEDP, chipEDT, chipPerfume, chipEDC;
    private TextView chipLongevityPoor, chipLongevityModerate, chipLongevityLong, chipLongevityVeryLong;
    private TextView chipSillageIntimate, chipSillageSoft, chipSillageModerate, chipSillageStrong;
    private TextView tvLongevityError, tvSillageError;

    private String selectedGender = null;
    private String selectedOilType = null;
    private String selectedLongevity = null;
    private String selectedSillage = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual_add);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        String prefillName = getIntent().getStringExtra("prefill_name");
        tvGenderError  = findViewById(R.id.tvGenderError);
        tvOilTypeError = findViewById(R.id.tvOilTypeError);
        // Required
        etName  = findViewById(R.id.etName);
        etBrand = findViewById(R.id.etBrand);
        tilName  = findViewById(R.id.tilName);
        tilBrand = findViewById(R.id.tilBrand);

        // Optional
        etYear     = findViewById(R.id.etYear);
        etPerfumer = findViewById(R.id.etPerfumer);
        etCountry  = findViewById(R.id.etCountry);
        etPrice    = findViewById(R.id.etPrice);
        tilYear     = findViewById(R.id.tilYear);
        tilPerfumer = findViewById(R.id.tilPerfumer);
        tilCountry  = findViewById(R.id.tilCountry);
        tilPrice    = findViewById(R.id.tilPrice);

        etTopNotes    = findViewById(R.id.etTopNotes);
        etMiddleNotes = findViewById(R.id.etMiddleNotes);
        etBaseNotes   = findViewById(R.id.etBaseNotes);
        etAccords     = findViewById(R.id.etAccords);
        tilTopNotes    = findViewById(R.id.tilTopNotes);
        tilMiddleNotes = findViewById(R.id.tilMiddleNotes);
        tilBaseNotes   = findViewById(R.id.tilBaseNotes);
        tilAccords     = findViewById(R.id.tilAccords);

        // Chip error labels
        tvLongevityError = findViewById(R.id.tvLongevityError);
        tvSillageError   = findViewById(R.id.tvSillageError);

        if (prefillName != null && !prefillName.isEmpty()) {
            etName.setText(prefillName);
        }

        // Gender chips
        chipUnisex = findViewById(R.id.chipUnisex);
        chipMale   = findViewById(R.id.chipMale);
        chipFemale = findViewById(R.id.chipFemale);
        chipUnisex.setOnClickListener(v -> setGenderChip("Unisex"));
        chipMale.setOnClickListener(v -> setGenderChip("Male"));
        chipFemale.setOnClickListener(v -> setGenderChip("Female"));

        // Oil type chips
        chipEDP     = findViewById(R.id.chipEDP);
        chipEDT     = findViewById(R.id.chipEDT);
        chipPerfume = findViewById(R.id.chipPerfume);
        chipEDC     = findViewById(R.id.chipEDC);
        chipEDP.setOnClickListener(v -> setOilChip("EDP"));
        chipEDT.setOnClickListener(v -> setOilChip("EDT"));
        chipPerfume.setOnClickListener(v -> setOilChip("Perfume"));
        chipEDC.setOnClickListener(v -> setOilChip("EDC"));

        // Longevity chips
        chipLongevityPoor     = findViewById(R.id.chipLongevityPoor);
        chipLongevityModerate = findViewById(R.id.chipLongevityModerate);
        chipLongevityLong     = findViewById(R.id.chipLongevityLong);
        chipLongevityVeryLong = findViewById(R.id.chipLongevityVeryLong);
        chipLongevityPoor.setOnClickListener(v -> setLongevityChip("Poor"));
        chipLongevityModerate.setOnClickListener(v -> setLongevityChip("Moderate"));
        chipLongevityLong.setOnClickListener(v -> setLongevityChip("Long lasting"));
        chipLongevityVeryLong.setOnClickListener(v -> setLongevityChip("Very long lasting"));

        // Sillage chips
        chipSillageIntimate = findViewById(R.id.chipSillageIntimate);
        chipSillageSoft     = findViewById(R.id.chipSillageSoft);
        chipSillageModerate = findViewById(R.id.chipSillageModerate);
        chipSillageStrong   = findViewById(R.id.chipSillageStrong);
        chipSillageIntimate.setOnClickListener(v -> setSillageChip("Intimate"));
        chipSillageSoft.setOnClickListener(v -> setSillageChip("Soft"));
        chipSillageModerate.setOnClickListener(v -> setSillageChip("Moderate"));
        chipSillageStrong.setOnClickListener(v -> setSillageChip("Strong"));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> attemptSave());
    }

    // ── Chip helpers ──────────────────────────────────────────────

    private void setGenderChip(String gender) {
        selectedGender = gender;
        applyChipState(chipUnisex, gender.equals("Unisex"));
        applyChipState(chipMale,   gender.equals("Male"));
        applyChipState(chipFemale, gender.equals("Female"));
    }

    private void setOilChip(String type) {
        selectedOilType = type;
        applyChipState(chipEDP,     type.equals("EDP"));
        applyChipState(chipEDT,     type.equals("EDT"));
        applyChipState(chipPerfume, type.equals("Perfume"));
        applyChipState(chipEDC,     type.equals("EDC"));
    }

    private void setLongevityChip(String value) {
        selectedLongevity = value.equals(selectedLongevity) ? null : value;
        applyChipState(chipLongevityPoor,     "Poor".equals(selectedLongevity));
        applyChipState(chipLongevityModerate, "Moderate".equals(selectedLongevity));
        applyChipState(chipLongevityLong,     "Long lasting".equals(selectedLongevity));
        applyChipState(chipLongevityVeryLong, "Very long lasting".equals(selectedLongevity));
        tvLongevityError.setVisibility(View.GONE); // clear error on selection
    }

    private void setSillageChip(String value) {
        selectedSillage = value.equals(selectedSillage) ? null : value;
        applyChipState(chipSillageIntimate, "Intimate".equals(selectedSillage));
        applyChipState(chipSillageSoft,     "Soft".equals(selectedSillage));
        applyChipState(chipSillageModerate, "Moderate".equals(selectedSillage));
        applyChipState(chipSillageStrong,   "Strong".equals(selectedSillage));
        tvSillageError.setVisibility(View.GONE); // clear error on selection
    }

    private void applyChipState(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.chip_selected : R.drawable.chip_unselected);
        chip.setTextColor(selected ? 0xFF111111 : 0xFFC9A96E);
    }

    // ── Validation ────────────────────────────────────────────────

    private boolean validate() {
        boolean valid = true;

        // Name
        if (TextUtils.isEmpty(etName.getText())) {
            tilName.setError("Fragrance name is required");
            valid = false;
        } else if (etName.getText().toString().trim().matches("[0-9]+")) {
            tilName.setError("Enter a valid fragrance name");
            valid = false;
        } else {
            tilName.setError(null);
        }

        // Brand
        if (TextUtils.isEmpty(etBrand.getText())) {
            tilBrand.setError("Brand is required");
            valid = false;
        } else if (etBrand.getText().toString().trim().matches("[0-9]+")) {
            tilBrand.setError("Enter a valid brand name");
            valid = false;
        } else {
            tilBrand.setError(null);
        }

        // Year
        String year = etYear.getText().toString().trim();
        if (TextUtils.isEmpty(year)) {
            tilYear.setError("Year is required");
            valid = false;
        } else {
            try {
                int y = Integer.parseInt(year);
                if (y < 1900 || y > 2100) {
                    tilYear.setError("Enter a valid year between 1900–2100");
                    valid = false;
                } else {
                    tilYear.setError(null);
                }
            } catch (NumberFormatException e) {
                tilYear.setError("Enter a valid year");
                valid = false;
            }
        }

        // Perfumer
        if (TextUtils.isEmpty(etPerfumer.getText())) {
            tilPerfumer.setError("Perfumer is required");
            valid = false;
        } else if (!hasEnoughLetters(etPerfumer.getText().toString().trim(), 2)) {
            tilPerfumer.setError("Enter a valid perfumer name");
            valid = false;
        } else {
            tilPerfumer.setError(null);
        }

        // Country
        if (TextUtils.isEmpty(etCountry.getText())) {
            tilCountry.setError("Country is required");
            valid = false;
        } else if (!hasEnoughLetters(etCountry.getText().toString().trim(), 2)) {
            tilCountry.setError("Enter a valid country name");
            valid = false;
        } else {
            tilCountry.setError(null);
        }

        // Price
        String price = etPrice.getText().toString().trim();
        if (TextUtils.isEmpty(price)) {
            tilPrice.setError("Price is required");
            valid = false;
        } else {
            try {
                double p = Double.parseDouble(price);
                if (p < 0) {
                    tilPrice.setError("Price cannot be negative");
                    valid = false;
                } else if (p > 100000) {
                    tilPrice.setError("Enter a realistic price");
                    valid = false;
                } else {
                    tilPrice.setError(null);
                }
            } catch (NumberFormatException e) {
                tilPrice.setError("Enter a valid price");
                valid = false;
            }
        }

        // Gender chip
        if (selectedGender == null) {
            chipUnisex.setBackgroundResource(R.drawable.chip_error);
            chipMale.setBackgroundResource(R.drawable.chip_error);
            chipFemale.setBackgroundResource(R.drawable.chip_error);
            tvGenderError.setVisibility(View.VISIBLE);
            tvGenderError.setText("Please select a gender");
            valid = false;
        } else {
            tvGenderError.setVisibility(View.GONE);
        }

        // Oil type chip
        if (selectedOilType == null) {
            chipEDP.setBackgroundResource(R.drawable.chip_error);
            chipEDT.setBackgroundResource(R.drawable.chip_error);
            chipPerfume.setBackgroundResource(R.drawable.chip_error);
            chipEDC.setBackgroundResource(R.drawable.chip_error);
            tvOilTypeError.setVisibility(View.VISIBLE);
            tvOilTypeError.setText("Please select a concentration");
            valid = false;
        } else {
            tvOilTypeError.setVisibility(View.GONE);
        }

        // Top notes
        String topRaw = etTopNotes.getText().toString().trim();
        if (TextUtils.isEmpty(topRaw)) {
            tilTopNotes.setError("Top notes are required");
            valid = false;
        } else if (!areNotesValid(topRaw)) {
            tilTopNotes.setError("Notes must be real words, e.g. Bergamot, Lemon");
            valid = false;
        } else {
            tilTopNotes.setError(null);
        }

        // Middle notes
        String midRaw = etMiddleNotes.getText().toString().trim();
        if (TextUtils.isEmpty(midRaw)) {
            tilMiddleNotes.setError("Heart notes are required");
            valid = false;
        } else if (!areNotesValid(midRaw)) {
            tilMiddleNotes.setError("Notes must be real words, e.g. Rose, Jasmine");
            valid = false;
        } else {
            tilMiddleNotes.setError(null);
        }

        // Base notes
        String baseRaw = etBaseNotes.getText().toString().trim();
        if (TextUtils.isEmpty(baseRaw)) {
            tilBaseNotes.setError("Base notes are required");
            valid = false;
        } else if (!areNotesValid(baseRaw)) {
            tilBaseNotes.setError("Notes must be real words, e.g. Sandalwood, Musk");
            valid = false;
        } else {
            tilBaseNotes.setError(null);
        }

        // Accords
        String accordsRaw = etAccords.getText().toString().trim();
        if (TextUtils.isEmpty(accordsRaw)) {
            tilAccords.setError("At least one accord is required");
            valid = false;
        } else if (!areNotesValid(accordsRaw)) {
            tilAccords.setError("Accords must be real words, e.g. woody, fresh");
            valid = false;
        } else {
            tilAccords.setError(null);
        }

        // Longevity chip
        if (selectedLongevity == null) {
            tvLongevityError.setVisibility(View.VISIBLE);
            tvLongevityError.setText("Please select longevity");
            valid = false;
        } else {
            tvLongevityError.setVisibility(View.GONE);
        }

        // Sillage chip
        if (selectedSillage == null) {
            tvSillageError.setVisibility(View.VISIBLE);
            tvSillageError.setText("Please select sillage");
            valid = false;
        } else {
            tvSillageError.setVisibility(View.GONE);
        }

        return valid;
    }

// ── Validation helpers ────────────────────────────────────────

    /** Every comma-separated token must have at least 2 letters and not be purely numeric */
    private boolean areNotesValid(String raw) {
        String[] tokens = raw.split(",");
        for (String token : tokens) {
            String t = token.trim();
            if (t.isEmpty()) continue;
            if (!hasEnoughLetters(t, 2)) return false;
            if (t.matches("[0-9. ]+")) return false;
            if (t.length() < 2) return false;
        }
        return true;
    }

    /** Returns true if the string contains at least [min] letter characters */
    private boolean hasEnoughLetters(String s, int min) {
        int count = 0;
        for (char c : s.toCharArray()) {
            if (Character.isLetter(c)) count++;
        }
        return count >= min;
    }

    // ── Save ──────────────────────────────────────────────────────

    private void attemptSave() {
        if (!validate()) {
            // Scroll to top so user sees the first error
            findViewById(R.id.scrollView).scrollTo(0, 0);
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show();
            return;
        }
        saveFragrance();
    }

    private void saveFragrance() {
        String name  = etName.getText().toString().trim();
        String brand = etBrand.getText().toString().trim();
        String uid   = auth.getCurrentUser().getUid();

        Map<String, Object> fragrance = new HashMap<>();
        fragrance.put("name",      name);
        fragrance.put("brand",     brand);
        fragrance.put("gender",    selectedGender);
        fragrance.put("oilType",   selectedOilType);
        fragrance.put("longevity", selectedLongevity);
        fragrance.put("sillage",   selectedSillage);
        fragrance.put("year",      etYear.getText().toString().trim());
        fragrance.put("perfumers", etPerfumer.getText().toString().trim());
        fragrance.put("country",   etCountry.getText().toString().trim());
        fragrance.put("price",     Double.parseDouble(etPrice.getText().toString().trim()));
        fragrance.put("submittedBy", uid);
        fragrance.put("submittedAt", System.currentTimeMillis());
        fragrance.put("status",    "pending");
        fragrance.put("isCustom",  true);

        Map<String, Object> notes = new HashMap<>();
        notes.put("Top",    parseNoteList(etTopNotes.getText().toString().trim()));
        notes.put("Middle", parseNoteList(etMiddleNotes.getText().toString().trim()));
        notes.put("Base",   parseNoteList(etBaseNotes.getText().toString().trim()));
        fragrance.put("notes", notes);
        fragrance.put("mainAccords", parseSimpleList(etAccords.getText().toString().trim()));

        db.collection("fragrances_pending")
                .add(fragrance)
                .addOnSuccessListener(ref -> {
                    setResult(RESULT_OK);
                    Toast.makeText(this,
                            "✓ " + name + " submitted for review. It will appear in search once approved.",
                            Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Submission failed. Check your connection.", Toast.LENGTH_SHORT).show());
    }

    // ── Helpers ───────────────────────────────────────────────────

    private List<Map<String, Object>> parseNoteList(String raw) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String note : raw.split(",")) {
            String trimmed = note.trim();
            if (!trimmed.isEmpty()) {
                Map<String, Object> m = new HashMap<>();
                m.put("name", trimmed);
                result.add(m);
            }
        }
        return result;
    }

    private List<String> parseSimpleList(String raw) {
        List<String> result = new ArrayList<>();
        for (String s : raw.split(",")) {
            String trimmed = s.trim();
            if (!trimmed.isEmpty()) result.add(trimmed);
        }
        return result;
    }
}