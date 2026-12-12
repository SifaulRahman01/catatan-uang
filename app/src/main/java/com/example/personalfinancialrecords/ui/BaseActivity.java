package com.example.personalfinancialrecords.ui;

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.example.personalfinancialrecords.util.PinManager;
import com.example.personalfinancialrecords.util.ScreenPrivacy;

/** Dasar semua layar aplikasi: tanda aman layar dan layar kunci PIN. */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void onStart() {
        super.onStart();
        ScreenPrivacy.apply(this);
        if (PinManager.onActivityStarted(this)) {
            startActivity(new Intent(this, LockActivity.class));
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        PinManager.onActivityStopped();
    }
}