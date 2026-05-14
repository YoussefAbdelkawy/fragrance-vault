package com.joecode.fragrancevault;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
        }
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        loadFragment(new CollectionFragment());
        bottomNav.setSelectedItemId(R.id.nav_collection);

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected;
            int id = item.getItemId();
            if (id == R.id.nav_home) selected = new HomeFragment();
            else if (id == R.id.nav_search) selected = new SearchFragment();
            else if (id == R.id.nav_collection) selected = new CollectionFragment();
            else if (id == R.id.nav_community) selected = new CommunityFragment();
            else if (id == R.id.nav_profile) selected = new ProfileFragment();
            else selected = new CollectionFragment();
            loadFragment(selected);
            return true;
        });

        getWindow().setDecorFitsSystemWindows(false);
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}