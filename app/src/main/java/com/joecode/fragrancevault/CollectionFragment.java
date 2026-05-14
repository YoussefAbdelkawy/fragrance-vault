package com.joecode.fragrancevault;

import android.os.Bundle;
import android.view.*;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

public class CollectionFragment extends Fragment {

    private TextView chipShelf, chipWishlist, chipStats;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_collection, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ViewPager2 viewPager = view.findViewById(R.id.collectionViewPager);
        chipShelf = view.findViewById(R.id.chipShelf);
        chipWishlist = view.findViewById(R.id.chipWishlist);
        chipStats = view.findViewById(R.id.chipStats);

        viewPager.setAdapter(new CollectionPagerAdapter(requireActivity()));

        // Chip click listeners
        chipShelf.setOnClickListener(v -> viewPager.setCurrentItem(0));
        chipWishlist.setOnClickListener(v -> viewPager.setCurrentItem(1));
        chipStats.setOnClickListener(v -> viewPager.setCurrentItem(2));

        // Update chips when page changes
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateChips(position);
            }
        });
    }

    private void updateChips(int position) {
        chipShelf.setBackgroundResource(position == 0 ? R.drawable.chip_selected : R.drawable.chip_unselected);
        chipShelf.setTextColor(position == 0 ? 0xFF111111 : 0xFFC9A96E);

        chipWishlist.setBackgroundResource(position == 1 ? R.drawable.chip_selected : R.drawable.chip_unselected);
        chipWishlist.setTextColor(position == 1 ? 0xFF111111 : 0xFFC9A96E);

        chipStats.setBackgroundResource(position == 2 ? R.drawable.chip_selected : R.drawable.chip_unselected);
        chipStats.setTextColor(position == 2 ? 0xFF111111 : 0xFFC9A96E);
    }

    static class CollectionPagerAdapter extends FragmentStateAdapter {
        CollectionPagerAdapter(FragmentActivity fa) { super(fa); }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0: return new ShelfFragment();
                case 1: return new WishlistFragment();
                case 2: return new StatsFragment();
                default: return new ShelfFragment();
            }
        }

        @Override
        public int getItemCount() { return 3; }
    }
}