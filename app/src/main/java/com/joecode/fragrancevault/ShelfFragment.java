package com.joecode.fragrancevault;

import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import com.bumptech.glide.Glide;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShelfFragment extends Fragment {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private List<Map<String, Object>> collection = new ArrayList<>();
    private ShelfAdapter adapter;
    private LinearLayout emptyState;
    private LinearLayout shelfLayout;
    private RecyclerView recyclerView;
    private FloatingActionButton fabAdd;

    private final ActivityResultLauncher<Intent> addLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> loadCollection()
    );

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_shelf, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db   = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        emptyState   = view.findViewById(R.id.emptyState);
        recyclerView = view.findViewById(R.id.shelfRecyclerView);
        fabAdd       = view.findViewById(R.id.fabAdd);
        shelfLayout  = view.findViewById(R.id.shelfLayout);

        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 4));
        adapter = new ShelfAdapter(collection);
        recyclerView.setAdapter(adapter);
        recyclerView.addItemDecoration(new ShelfDecoration(4));

        adapter.setOnDeleteListener((position, item) -> {
            if (auth.getCurrentUser() == null) return;
            String uid   = auth.getCurrentUser().getUid();
            String docId = (String) item.get("docId");
            String name  = (String) item.get("name");

            androidx.appcompat.app.AlertDialog dialog =
                    new androidx.appcompat.app.AlertDialog.Builder(getContext())
                            .setTitle("Remove from shelf?")
                            .setMessage("Remove " + name + " from your collection?")
                            .setPositiveButton("Remove", (d, which) -> {
                                db.collection("users").document(uid)
                                        .collection("collection").document(docId)
                                        .delete()
                                        .addOnSuccessListener(unused -> {
                                            collection.remove(position);
                                            adapter.notifyItemRemoved(position);
                                            boolean isEmpty = collection.isEmpty();
                                            emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                                            shelfLayout.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                                            fabAdd.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                                        });
                            })
                            .setNegativeButton("Cancel", null)
                            .show();

            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(0xFFE53935);
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(0xFF888888);
        });

        MaterialButton btnAddFragrance = view.findViewById(R.id.btnAddFragrance);
        btnAddFragrance.setOnClickListener(v -> {
            if (auth.getCurrentUser() == null) {
                Toast.makeText(getContext(), "Please sign in to add fragrances",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            addLauncher.launch(new Intent(getActivity(), AddFragranceActivity.class));
        });

        fabAdd.setOnClickListener(v -> {
            if (auth.getCurrentUser() == null) {
                Toast.makeText(getContext(), "Please sign in to add fragrances",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            addLauncher.launch(new Intent(getActivity(), AddFragranceActivity.class));
        });

        loadCollection();
    }

    private void loadCollection() {
        if (auth.getCurrentUser() == null) {
            emptyState.setVisibility(View.VISIBLE);
            shelfLayout.setVisibility(View.GONE);
            fabAdd.setVisibility(View.GONE);
            return;
        }
        String uid = auth.getCurrentUser().getUid();
        db.collection("users").document(uid).collection("collection")
                .get()
                .addOnSuccessListener(snapshots -> {
                    collection.clear();
                    for (com.google.firebase.firestore.QueryDocumentSnapshot doc : snapshots) {
                        Map<String, Object> data = new HashMap<>(doc.getData());
                        data.put("docId", doc.getId());
                        collection.add(data);
                    }
                    adapter.notifyDataSetChanged();
                    boolean isEmpty = collection.isEmpty();
                    emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                    shelfLayout.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                    fabAdd.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                });
    }

    // ── Adapter ───────────────────────────────────────────────────

    static class ShelfAdapter extends RecyclerView.Adapter<ShelfAdapter.ViewHolder> {

        interface OnDeleteListener {
            void onDelete(int position, Map<String, Object> item);
        }

        private final List<Map<String, Object>> items;
        private OnDeleteListener deleteListener;

        void setOnDeleteListener(OnDeleteListener listener) {
            this.deleteListener = listener;
        }

        ShelfAdapter(List<Map<String, Object>> items) { this.items = items; }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_shelf_spine, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);
            String name     = (String) item.get("name");
            String imageUrl = (String) item.get("imageUrl");

            holder.tvName.setText(name);

            String finalImageUrl = imageUrl;
            if (finalImageUrl != null && !finalImageUrl.isEmpty()) {
                if (finalImageUrl.endsWith(".jpg")) {
                    finalImageUrl = finalImageUrl.replace(".jpg", ".webp");
                }
                Glide.with(holder.itemView.getContext())
                        .load(finalImageUrl)
                        .placeholder(android.R.color.transparent)
                        .error(android.R.color.transparent)
                        .into(holder.ivBottle);
            }

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(holder.itemView.getContext(),
                        FragranceDetailActivity.class);
                intent.putExtra("fragrance", new HashMap<>(item));
                holder.itemView.getContext().startActivity(intent);
            });

            holder.itemView.setOnLongClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDelete(holder.getAdapterPosition(), item);
                }
                return true;
            });
        }

        @Override public int getItemCount() { return items.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            ImageView ivBottle;
            TextView tvName;
            ViewHolder(View v) {
                super(v);
                ivBottle = v.findViewById(R.id.ivSpineBottle);
                tvName   = v.findViewById(R.id.tvSpineName);
            }
        }
    }

    // ── Shelf decoration ──────────────────────────────────────────

    static class ShelfDecoration extends RecyclerView.ItemDecoration {
        private final android.graphics.Paint shelfPaint;
        private final android.graphics.Paint shadowPaint;
        private final int spanCount;

        ShelfDecoration(int spanCount) {
            this.spanCount = spanCount;
            shelfPaint  = new android.graphics.Paint();
            shelfPaint.setColor(0xFF6B3F1A);
            shadowPaint = new android.graphics.Paint();
            shadowPaint.setColor(0xFF3D2810);
        }

        @Override
        public void onDrawOver(android.graphics.Canvas c,
                               RecyclerView parent,
                               RecyclerView.State state) {
            int childCount = parent.getChildCount();
            for (int i = 0; i < childCount; i++) {
                View child    = parent.getChildAt(i);
                int position  = parent.getChildAdapterPosition(child);
                if ((position + 1) % spanCount == 0 ||
                        position == parent.getAdapter().getItemCount() - 1) {
                    float top = child.getBottom();
                    c.drawRect(0, top, parent.getWidth(), top + 8,  shelfPaint);
                    c.drawRect(0, top + 8, parent.getWidth(), top + 12, shadowPaint);
                }
            }
        }

        @Override
        public void getItemOffsets(android.graphics.Rect outRect, View view,
                                   RecyclerView parent, RecyclerView.State state) {
            outRect.bottom = 12;
        }
    }
}